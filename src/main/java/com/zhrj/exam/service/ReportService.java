package com.zhrj.exam.service;

import java.time.LocalDate;

public interface ReportService {
    byte[] generateUserReport(LocalDate date) throws Exception;
}
