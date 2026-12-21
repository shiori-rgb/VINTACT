package com.vintact.vintact.service;

import com.vintact.vintact.domain.WineTalk;
import com.vintact.vintact.mapper.WineTalkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WineTalkService {
    private final WineTalkMapper mapper;

    public WineTalkService(WineTalkMapper mapper) {
        this.mapper = mapper;
    }

    public List<WineTalk> findByWineId(Long wineId) {
        return mapper.findByWineId(wineId);
    }

    @Transactional
    public void replace(Long wineId, List<String> texts) {
        mapper.deleteByWineId(wineId);
        int order = 0;
        if (texts == null) return;
        for (String text : texts) {
            if (text == null || text.trim().isEmpty()) continue;
            WineTalk talk = new WineTalk();
            talk.setWineId(wineId);
            talk.setTalkText(text.trim());
            talk.setSortOrder(order++);
            mapper.insert(talk);
        }
    }
}
