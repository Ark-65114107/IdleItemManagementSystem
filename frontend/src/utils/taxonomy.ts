import type { TaxonomyVO } from '@/api/taxonomy'

export interface CascaderOption {
  value: number
  label: string
  children?: CascaderOption[]
}

export function taxonomyToCascaderOptions(nodes: TaxonomyVO[]): CascaderOption[] {
  return nodes.map((node) => ({
    value: node.id,
    label: node.name,
    children: node.children?.length ? taxonomyToCascaderOptions(node.children) : undefined,
  }))
}

/** 扁平列表，用于下拉（展示完整路径） */
export function flattenTaxonomyOptions(nodes: TaxonomyVO[]): { id: number; label: string }[] {
  const result: { id: number; label: string }[] = []
  function walk(list: TaxonomyVO[]) {
    for (const node of list) {
      result.push({
        id: node.id,
        label: node.fullPath || node.name,
      })
      if (node.children?.length) {
        walk(node.children)
      }
    }
  }
  walk(nodes)
  return result
}

/** 首页展示一级分类 */
export function getRootTaxonomies(tree: TaxonomyVO[]): TaxonomyVO[] {
  return tree
}
