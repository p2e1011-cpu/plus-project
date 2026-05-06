package com.droppick.domain.event.service;

import com.droppick.domain.event.entity.Event;
import com.droppick.domain.event.repository.EventRepository;
import com.droppick.global.exception.CustomException;
import com.droppick.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;

    public Event getEventByProductId(Long productId) {
        return eventRepository.findByProductId(productId)
                .orElseThrow(() -> new CustomException(ErrorCode.EVENT_NOT_FOUND));
    }
}
