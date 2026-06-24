package com.speedemulator.admin.controller.api;

import com.speedemulator.admin.dto.AnnouncementConfigResponse;
import com.speedemulator.admin.dto.ApiResponse;
import com.speedemulator.admin.service.AnnouncementConfigService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/front")
public class FrontAnnouncementApiController {
    private final AnnouncementConfigService announcementConfigService;

    public FrontAnnouncementApiController(AnnouncementConfigService announcementConfigService) {
        this.announcementConfigService = announcementConfigService;
    }

    @GetMapping("/announcement")
    public ApiResponse<AnnouncementConfigResponse> announcement() {
        return ApiResponse.ok(announcementConfigService.toResponse(announcementConfigService.getOrCreate()));
    }
}
