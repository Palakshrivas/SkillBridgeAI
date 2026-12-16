package com.skillbridge.service.impl;

import com.skillbridge.entity.StudentProfile;
import com.skillbridge.repository.StudentProfileRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Tracks daily activity and the learning streak (consecutive days with at least one real activity). */
@Component
public class ActivityTracker {

    private final StudentProfileRepository studentProfileRepository;

    public ActivityTracker(StudentProfileRepository studentProfileRepository) {
        this.studentProfileRepository = studentProfileRepository;
    }

    @Transactional
    public void touch(StudentProfile profile) {
        if (profile == null) {
            return;
        }
        Instant now = Instant.now();
        Instant last = profile.getLastActiveAt();
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        if (last == null) {
            profile.setLearningStreak(1);
        } else {
            LocalDate lastDay = LocalDate.ofInstant(last, ZoneOffset.UTC);
            if (lastDay.equals(today)) {
                // already counted today
            } else if (lastDay.equals(today.minusDays(1))) {
                profile.setLearningStreak(profile.getLearningStreak() + 1);
            } else {
                profile.setLearningStreak(1);
            }
        }
        profile.setLastActiveAt(now);
        studentProfileRepository.save(profile);
    }

    public long daysSinceLastActivity(StudentProfile profile) {
        if (profile.getLastActiveAt() == null) {
            return Long.MAX_VALUE;
        }
        return Duration.between(profile.getLastActiveAt(), Instant.now()).toDays();
    }
}
