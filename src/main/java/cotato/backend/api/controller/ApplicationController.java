package cotato.backend.api.controller;

import cotato.backend.api.dto.response.DefaultIdResponse;
import cotato.backend.common.dto.DataResponse;
import cotato.backend.domain.application.application.ApplicationService;
import cotato.backend.domain.application.dto.request.ApplicationRequest;
import cotato.backend.domain.application.dto.response.ApplicationDetailResponse;
import cotato.backend.domain.application.dto.response.ApplicationListResponse;
import cotato.backend.domain.like.dto.request.LikeRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "지원서(Application) 관리", description = "지원서 생성, 조회, 페이징 리스트 조회 및 좋아요 기능을 담당하는 API 그룹입니다.")
@RestController
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@RequestMapping("/api/application")
public class ApplicationController {

    private final ApplicationService applicationService;

    // 지원서 생성
    @Operation(
            summary = "지원서 작성/생성",
            description = "새로운 지원서를 작성하고 데이터베이스에 등록합니다."
    )
    @ApiResponse(responseCode = "201", description = "지원서 생성 성공")
    @PostMapping
    public ResponseEntity<DataResponse<DefaultIdResponse>> createApplication(@Valid @RequestBody ApplicationRequest request) {
        Long id = applicationService.createApplication(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                DataResponse.created(DefaultIdResponse.of(id))
        );
    }

    // 지원서 상세 조회
    @Operation(
            summary = "지원서 상세 조회",
            description = "지정된 ID를 가진 특정 지원서의 세부 내용을 조회합니다."
    )
    @ApiResponse(responseCode = "200", description = "지원서 상세 조회 성공")
    @GetMapping("/{id}")
    public ResponseEntity<DataResponse<ApplicationDetailResponse>> getApplicationDetail(@PathVariable("id") Long id) {
        ApplicationDetailResponse response = applicationService.getApplicationDetail(id);
        return ResponseEntity.ok(DataResponse.from(response));
    }

    // 지원서 리스트 조회
    @Operation(
            summary = "지원서 목록 페이징 조회",
            description = "필터(filterBy), 기수(period), 페이지 번호 및 사이즈를 기반으로 지원서 목록을 페이징 조회합니다."
    )
    @ApiResponse(responseCode = "200", description = "지원서 목록 조회 성공")
    @GetMapping("/list")
    public ResponseEntity<DataResponse<Page<ApplicationListResponse>>> getApplicationList(
            @RequestParam(required = false) String filterBy,
            @RequestParam(required = false) Integer period,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize
    ) {
        Page<ApplicationListResponse> listPage = applicationService.getApplicationList(filterBy, period, page, pageSize);

        return ResponseEntity.ok(DataResponse.from(listPage));
    }

    // 지원서 좋아요
    @Operation(
            summary = "지원서 좋아요 토글/추가",
            description = "특정 운영진(staffId)이 해당 지원서에 좋아요를 누릅니다."
    )
    @ApiResponse(responseCode = "200", description = "지원서 좋아요 반영 성공")
    @PostMapping("/{id}/like")
    public ResponseEntity<DataResponse<Void>> likeApplication(@PathVariable("id") Long applicationId, @Valid @RequestBody LikeRequest request) {

        applicationService.likeApplication(applicationId, request.staffId());
        return ResponseEntity.ok(DataResponse.ok());
    }
}