package com.fees.service;

import com.fees.entity.Anomaly;
import com.fees.repository.AnomalyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AnomalyService {

    private final AnomalyRepository anomalyRepository;

    public List<Anomaly> listAnomalies() {
        return anomalyRepository.findAll();
    }
}
