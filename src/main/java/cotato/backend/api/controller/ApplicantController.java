package cotato.backend.api.controller;

import cotato.backend.common.dto.DataResponse;
import cotato.backend.domain.applicant.application.ApplicantService;
import cotato.backend.domain.applicant.dto.request.ApplicantRequest;
import cotato.backend.domain.applicant.dto.response.ApplicantResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "지원자(Applicant) 관리", description = "지원자 정보 조회 및 수정을 담당하는 API 그룹입니다.")
@RestController
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@RequestMapping("/api/applicant")
public class ApplicantController {
    private final ApplicantService applicantService;

    // 지원자 조회
    @Operation(
            summary = "지원자 단건 조회",
            description = "지정된 ID를 가진 지원자의 상세 정보를 조회합니다."
    )
    @ApiResponse(responseCode = "200", description = "지원자 조회 성공")
    @GetMapping("/{id}")
    public ResponseEntity<DataResponse<ApplicantResponse>> getStaff(@PathVariable Long id) {
        ApplicantResponse response = applicantService.getApplicant(id);
        return ResponseEntity.ok(DataResponse.from(response));
    }

    // 지원자 정보 수정
    @Operation(
            summary = "지원자 정보 수정",
            description = "지정된 ID를 가진 지원자의 인적 사항이나 지원 정보를 수정합니다."
    )
    @ApiResponse(responseCode = "200", description = "지원자 정보 수정 성공")
    @PutMapping("/{id}")
    public ResponseEntity<DataResponse<ApplicantResponse>> updateStaff(@PathVariable Long id, @RequestBody ApplicantRequest request) {
        ApplicantResponse response = applicantService.updateApplicant(id, request);
        return ResponseEntity.ok(DataResponse.from(response));
    }
}