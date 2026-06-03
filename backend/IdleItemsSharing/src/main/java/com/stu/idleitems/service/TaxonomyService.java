package com.stu.idleitems.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.stu.idleitems.common.BusinessException;
import com.stu.idleitems.common.TaxonomyConstants;
import com.stu.idleitems.dto.TaxonomyCreateRequest;
import com.stu.idleitems.dto.TaxonomyUpdateRequest;
import com.stu.idleitems.dto.TaxonomyVO;
import com.stu.idleitems.entity.ShareTaxonomy;
import com.stu.idleitems.mapper.ShareTaxonomyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TaxonomyService {

    private final ShareTaxonomyMapper shareTaxonomyMapper;

    public List<TaxonomyVO> listEnabled() {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        List<ShareTaxonomy> enabled = map.values().stream()
                .filter(t -> t.getIsEnabled() != null && t.getIsEnabled() == 1)
                .filter(t -> isBranchEnabled(t, map))
                .sorted(taxonomyComparator())
                .toList();
        return buildTree(enabled, map);
    }

    public List<TaxonomyVO> listAll() {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        List<ShareTaxonomy> all = map.values().stream()
                .sorted(taxonomyComparator())
                .toList();
        return buildTree(all, map);
    }

    public List<TaxonomyVO> listEnabledFlat() {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        return map.values().stream()
                .filter(t -> t.getIsEnabled() != null && t.getIsEnabled() == 1)
                .filter(t -> isBranchEnabled(t, map))
                .sorted(taxonomyComparator())
                .map(t -> toVO(t, map, false))
                .toList();
    }

    public TaxonomyVO getById(Long id) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        ShareTaxonomy taxonomy = requireById(id, map);
        return toVO(taxonomy, map, false);
    }

    @Transactional
    public TaxonomyVO create(TaxonomyCreateRequest request) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        Long parentId = request.getParentId();
        validateParentForNew(parentId, map);
        assertNameUniqueUnderParent(request.getName(), parentId, null, map);

        ShareTaxonomy taxonomy = new ShareTaxonomy();
        taxonomy.setParentId(parentId);
        taxonomy.setName(request.getName().trim());
        taxonomy.setSortWeight(request.getSortWeight() != null ? request.getSortWeight() : 0);
        taxonomy.setIsEnabled(1);
        shareTaxonomyMapper.insert(taxonomy);
        map.put(taxonomy.getId(), taxonomy);
        return toVO(taxonomy, map, false);
    }

    @Transactional
    public TaxonomyVO update(Long id, TaxonomyUpdateRequest request) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        ShareTaxonomy taxonomy = requireById(id, map);
        Long newParentId = request.getParentId();
        if (!Objects.equals(taxonomy.getParentId(), newParentId)) {
            validateParentForMove(id, newParentId, map);
        }
        assertNameUniqueUnderParent(request.getName(), newParentId, id, map);

        taxonomy.setParentId(newParentId);
        taxonomy.setName(request.getName().trim());
        taxonomy.setSortWeight(request.getSortWeight());
        taxonomy.setIsEnabled(Boolean.TRUE.equals(request.getEnabled()) ? 1 : 0);
        shareTaxonomyMapper.updateById(taxonomy);
        return toVO(taxonomy, map, false);
    }

    @Transactional
    public TaxonomyVO updateStatus(Long id, boolean enabled) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        ShareTaxonomy taxonomy = requireById(id, map);
        taxonomy.setIsEnabled(enabled ? 1 : 0);
        shareTaxonomyMapper.updateById(taxonomy);
        return toVO(taxonomy, map, false);
    }

    public ShareTaxonomy requireEnabledById(Long id) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        ShareTaxonomy taxonomy = requireById(id, map);
        if (taxonomy.getIsEnabled() == null || taxonomy.getIsEnabled() != 1) {
            throw new BusinessException(400, "分类已停用");
        }
        if (!isBranchEnabled(taxonomy, map)) {
            throw new BusinessException(400, "分类或其上级分类已停用");
        }
        return taxonomy;
    }

    public List<Long> collectSelfAndDescendantIds(Long taxonomyId) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        requireById(taxonomyId, map);
        Set<Long> ids = new HashSet<>();
        collectDescendants(taxonomyId, map, ids);
        return new ArrayList<>(ids);
    }

    /**
     * 关键词模糊匹配分类名称或完整路径（如「数码 / 手机」），返回匹配节点及其子孙分类 ID（仅启用分支）。
     */
    public List<Long> findEnabledIdsMatchingKeyword(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            return List.of();
        }
        String kw = keyword.trim().toLowerCase();
        Map<Long, ShareTaxonomy> map = loadAllMap();
        Set<Long> matched = new HashSet<>();
        for (ShareTaxonomy taxonomy : map.values()) {
            if (taxonomy.getIsEnabled() == null || taxonomy.getIsEnabled() != 1) {
                continue;
            }
            if (!isBranchEnabled(taxonomy, map)) {
                continue;
            }
            String name = taxonomy.getName();
            String fullPath = buildFullPath(taxonomy, map);
            if (containsIgnoreCase(name, kw) || containsIgnoreCase(fullPath, kw)) {
                collectDescendants(taxonomy.getId(), map, matched);
            }
        }
        return matched.stream()
                .filter(id -> {
                    ShareTaxonomy t = map.get(id);
                    return t != null && t.getIsEnabled() != null && t.getIsEnabled() == 1
                            && isBranchEnabled(t, map);
                })
                .toList();
    }

    private boolean containsIgnoreCase(String text, String keywordLower) {
        return text != null && text.toLowerCase().contains(keywordLower);
    }

    public String buildFullPath(Long taxonomyId) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        ShareTaxonomy taxonomy = map.get(taxonomyId);
        if (taxonomy == null) {
            return null;
        }
        return buildFullPath(taxonomy, map);
    }

    public Map<Long, String> buildFullPathMap(List<Long> taxonomyIds) {
        Map<Long, ShareTaxonomy> map = loadAllMap();
        Map<Long, String> result = new HashMap<>();
        for (Long id : taxonomyIds) {
            ShareTaxonomy taxonomy = map.get(id);
            if (taxonomy != null) {
                result.put(id, buildFullPath(taxonomy, map));
            }
        }
        return result;
    }

    private Map<Long, ShareTaxonomy> loadAllMap() {
        return shareTaxonomyMapper.selectList(new LambdaQueryWrapper<ShareTaxonomy>()
                        .orderByAsc(ShareTaxonomy::getSortWeight)
                        .orderByAsc(ShareTaxonomy::getId))
                .stream()
                .collect(Collectors.toMap(ShareTaxonomy::getId, t -> t));
    }

    private Comparator<ShareTaxonomy> taxonomyComparator() {
        return Comparator
                .comparing(ShareTaxonomy::getSortWeight, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(ShareTaxonomy::getId);
    }

    private List<TaxonomyVO> buildTree(List<ShareTaxonomy> nodes, Map<Long, ShareTaxonomy> map) {
        Map<Long, TaxonomyVO> voMap = new HashMap<>();
        for (ShareTaxonomy node : nodes) {
            voMap.put(node.getId(), toVO(node, map, true));
        }
        List<TaxonomyVO> roots = new ArrayList<>();
        for (ShareTaxonomy node : nodes) {
            TaxonomyVO vo = voMap.get(node.getId());
            if (node.getParentId() == null) {
                roots.add(vo);
            } else {
                TaxonomyVO parent = voMap.get(node.getParentId());
                if (parent != null) {
                    parent.getChildren().add(vo);
                } else {
                    roots.add(vo);
                }
            }
        }
        sortTree(roots);
        return roots;
    }

    private void sortTree(List<TaxonomyVO> nodes) {
        nodes.sort(Comparator
                .comparing(TaxonomyVO::getSortWeight, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(TaxonomyVO::getId));
        for (TaxonomyVO node : nodes) {
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                sortTree(node.getChildren());
            }
        }
    }

    private void collectDescendants(Long id, Map<Long, ShareTaxonomy> map, Set<Long> ids) {
        ids.add(id);
        for (ShareTaxonomy t : map.values()) {
            if (id.equals(t.getParentId())) {
                collectDescendants(t.getId(), map, ids);
            }
        }
    }

    private int resolveLevel(Long id, Map<Long, ShareTaxonomy> map) {
        ShareTaxonomy t = map.get(id);
        if (t == null) {
            return 0;
        }
        if (t.getParentId() == null) {
            return 1;
        }
        return 1 + resolveLevel(t.getParentId(), map);
    }

    private void validateParentForNew(Long parentId, Map<Long, ShareTaxonomy> map) {
        if (parentId == null) {
            return;
        }
        ShareTaxonomy parent = requireById(parentId, map);
        int parentLevel = resolveLevel(parent.getId(), map);
        if (parentLevel >= TaxonomyConstants.MAX_LEVEL) {
            throw new BusinessException(400, "最多支持三级分类，无法在三级分类下再创建子分类");
        }
    }

    private void validateParentForMove(Long id, Long newParentId, Map<Long, ShareTaxonomy> map) {
        if (newParentId == null) {
            int subtreeMaxDepth = maxSubtreeDepth(id, map);
            if (subtreeMaxDepth > TaxonomyConstants.MAX_LEVEL) {
                throw new BusinessException(400, "子分类层级过深，无法调整为一级分类");
            }
            return;
        }
        if (newParentId.equals(id)) {
            throw new BusinessException(400, "不能将分类设置为自己的父级");
        }
        if (isDescendant(id, newParentId, map)) {
            throw new BusinessException(400, "不能将分类移动到其子分类下");
        }
        ShareTaxonomy parent = requireById(newParentId, map);
        int parentLevel = resolveLevel(parent.getId(), map);
        int subtreeDepth = maxSubtreeDepth(id, map);
        if (parentLevel + subtreeDepth > TaxonomyConstants.MAX_LEVEL) {
            throw new BusinessException(400, "移动后将超过三级分类限制");
        }
    }

    private boolean isDescendant(Long ancestorId, Long nodeId, Map<Long, ShareTaxonomy> map) {
        ShareTaxonomy node = map.get(nodeId);
        while (node != null && node.getParentId() != null) {
            if (ancestorId.equals(node.getParentId())) {
                return true;
            }
            node = map.get(node.getParentId());
        }
        return false;
    }

    private int maxSubtreeDepth(Long id, Map<Long, ShareTaxonomy> map) {
        int max = 1;
        for (ShareTaxonomy t : map.values()) {
            if (id.equals(t.getParentId())) {
                max = Math.max(max, 1 + maxSubtreeDepth(t.getId(), map));
            }
        }
        return max;
    }

    private boolean isBranchEnabled(ShareTaxonomy taxonomy, Map<Long, ShareTaxonomy> map) {
        ShareTaxonomy current = taxonomy;
        while (current != null) {
            if (current.getIsEnabled() == null || current.getIsEnabled() != 1) {
                return false;
            }
            if (current.getParentId() == null) {
                break;
            }
            current = map.get(current.getParentId());
        }
        return true;
    }

    private ShareTaxonomy requireById(Long id, Map<Long, ShareTaxonomy> map) {
        ShareTaxonomy taxonomy = map.get(id);
        if (taxonomy == null) {
            taxonomy = shareTaxonomyMapper.selectById(id);
        }
        if (taxonomy == null) {
            throw new BusinessException(404, "分类不存在");
        }
        return taxonomy;
    }

    private void assertNameUniqueUnderParent(String name, Long parentId, Long excludeId, Map<Long, ShareTaxonomy> map) {
        String trimmed = name.trim();
        boolean exists = map.values().stream()
                .anyMatch(t -> trimmed.equals(t.getName())
                        && Objects.equals(parentId, t.getParentId())
                        && (excludeId == null || !excludeId.equals(t.getId())));
        if (exists) {
            throw new BusinessException(400, "同一层级下分类名称已存在");
        }
    }

    private String buildFullPath(ShareTaxonomy taxonomy, Map<Long, ShareTaxonomy> map) {
        List<String> names = new ArrayList<>();
        ShareTaxonomy current = taxonomy;
        while (current != null) {
            names.add(0, current.getName());
            if (current.getParentId() == null) {
                break;
            }
            current = map.get(current.getParentId());
        }
        return String.join(" / ", names);
    }

    private TaxonomyVO toVO(ShareTaxonomy taxonomy, Map<Long, ShareTaxonomy> map, boolean withChildren) {
        TaxonomyVO vo = new TaxonomyVO();
        vo.setId(taxonomy.getId());
        vo.setParentId(taxonomy.getParentId());
        vo.setName(taxonomy.getName());
        vo.setSortWeight(taxonomy.getSortWeight());
        vo.setEnabled(taxonomy.getIsEnabled() != null && taxonomy.getIsEnabled() == 1);
        vo.setLevel(resolveLevel(taxonomy.getId(), map));
        vo.setFullPath(buildFullPath(taxonomy, map));
        if (!withChildren) {
            vo.setChildren(new ArrayList<>());
        }
        return vo;
    }
}
