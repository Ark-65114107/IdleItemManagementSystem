package com.stu.idleitems.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.stu.idleitems.entity.ShareEventTrack;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ShareEventTrackMapper extends BaseMapper<ShareEventTrack> {

    @Select("""
            SELECT COUNT(DISTINCT account_id) FROM share_event_track
            WHERE account_id IS NOT NULL AND event_time >= #{since}
            """)
    Long countActiveUsersSince(@Param("since") LocalDateTime since);

    @Select("""
            SELECT DATE(event_time) AS dayKey, COUNT(DISTINCT account_id) AS cnt
            FROM share_event_track
            WHERE account_id IS NOT NULL AND event_time >= #{since}
            GROUP BY DATE(event_time)
            """)
    List<Map<String, Object>> countActiveUsersByDay(@Param("since") LocalDateTime since);
}
