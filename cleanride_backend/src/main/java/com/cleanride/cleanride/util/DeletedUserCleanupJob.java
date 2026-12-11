package com.cleanride.cleanride.util;

import com.cleanride.cleanride.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DeletedUserCleanupJob {

    private final UserService userService;
    @Scheduled(cron = "0 0 3 * * *")
    public void permanentRemoveDeletedUsers() {
        int removed = userService.permanentRemoveDeletedUsers();
        log.info("Permanently removed {} soft-deleted users older than 90 days", removed);
    }
}