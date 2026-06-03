package com.stu.idleitems.service;

import com.stu.idleitems.entity.ShareEventTrack;
import com.stu.idleitems.mapper.ShareEventTrackMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EventTrackService {

    private final ShareEventTrackMapper shareEventTrackMapper;

    public void track(Long accountId, String eventCode, String refType, Long refId) {
        ShareEventTrack event = new ShareEventTrack();
        event.setAccountId(accountId);
        event.setEventCode(eventCode);
        event.setRefType(refType);
        event.setRefId(refId);
        event.setEventTime(LocalDateTime.now());
        shareEventTrackMapper.insert(event);
    }
}
