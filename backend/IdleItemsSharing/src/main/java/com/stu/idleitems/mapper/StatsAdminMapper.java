package com.stu.idleitems.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface StatsAdminMapper {

    @Select("""
            SELECT t.id AS taxonomyId, t.name AS taxonomyName, COUNT(l.id) AS listingCount
            FROM share_taxonomy t
            LEFT JOIN share_listing l ON l.taxonomy_id = t.id
                AND l.is_deleted = 0 AND l.moderation_status = 'APPROVED'
            GROUP BY t.id, t.name
            ORDER BY listingCount DESC, t.sort_weight ASC
            LIMIT #{limit}
            """)
    List<Map<String, Object>> selectTaxonomyHeat(@Param("limit") int limit);

    @Select("""
            SELECT DATE(created_at) AS dayKey, COUNT(*) AS cnt
            FROM share_listing
            WHERE is_deleted = 0 AND created_at >= #{since}
            GROUP BY DATE(created_at)
            """)
    List<Map<String, Object>> countListingsByDay(@Param("since") LocalDateTime since);

    @Select("""
            SELECT DATE(applied_at) AS dayKey, COUNT(*) AS cnt
            FROM share_participation
            WHERE applied_at >= #{since}
            GROUP BY DATE(applied_at)
            """)
    List<Map<String, Object>> countApplicationsByDay(@Param("since") LocalDateTime since);
}
