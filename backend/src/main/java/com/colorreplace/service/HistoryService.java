package com.colorreplace.service;

import com.colorreplace.entity.HistoryRecord;
import com.colorreplace.repository.HistoryRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class HistoryService {

    @Autowired
    private HistoryRecordRepository historyRepository;

    public List<HistoryRecord> getRecentHistory(int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return historyRepository.findAll(pageable).getContent();
    }

    @Transactional
    public HistoryRecord saveHistory(String srcColor, String dstColor, Double tolerance, String algorithm) {
        HistoryRecord record = new HistoryRecord(srcColor, dstColor, tolerance, algorithm);
        HistoryRecord saved = historyRepository.save(record);
        
        cleanupOldHistory();
        return saved;
    }

    @Transactional
    public void cleanupOldHistory() {
        long count = historyRepository.count();
        if (count > 10) {
            List<HistoryRecord> allRecords = historyRepository.findAllOrderByCreatedAtDesc(
                PageRequest.of(0, (int) count, Sort.by(Sort.Direction.DESC, "createdAt"))
            ).getContent();
            
            for (int i = 10; i < allRecords.size(); i++) {
                historyRepository.delete(allRecords.get(i));
            }
        }
    }

    @Transactional
    public void deleteHistory(Long id) {
        historyRepository.deleteById(id);
    }

    @Transactional
    public void deleteAllHistory() {
        historyRepository.deleteAll();
    }
}
