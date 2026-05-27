package cotato.backend.api.controller;

import cotato.backend.domain.staff.application.StaffService;
import cotato.backend.domain.staff.dto.request.StaffRequest;
import cotato.backend.domain.staff.dto.response.StaffResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import cotato.backend.api.dto.response.DefaultIdResponse;
import cotato.backend.common.dto.DataResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

@Tag(name = "운영진(Staff) 관리", description = "운영진 등록, 조회 및 정보 수정을 담당하는 API 그룹입니다.")
@RestController
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
@RequestMapping("/api/staff")
public class StaffController {

    private final StaffService staffService;

    // 운영진 등록
    @Operation(
            summary = "운영진 신규 등록",
            description = "새로운 운영진의 인적 사항을 시스템에 등록합니다."
    )
    @ApiResponse(responseCode = "201", description = "운영진 등록 성공")
    @PostMapping
    public ResponseEntity<DataResponse<DefaultIdResponse>> save(@RequestBody StaffRequest request) {
        Long id = staffService.createStaff(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
                DataResponse.created(DefaultIdResponse.of(id))
        );
    }

    // 운영진 조회
    @Operation(
            summary = "운영진 단건 조회",
            description = "지정된 ID를 가진 특정 운영진의 상세 정보를 조회합니다."
    )
    @ApiResponse(responseCode = "200", description = "운영진 조회 성공")
    @GetMapping("/{id}")
    public ResponseEntity<DataResponse<StaffResponse>> getStaff(@PathVariable Long id) {
        StaffResponse response = staffService.getStaff(id);
        return ResponseEntity.ok(DataResponse.from(response));
    }

    // 운영진 정보 수정
    @Operation(
            summary = "운영진 정보 수정",
            description = "지정된 ID를 가진 운영진의 상세 정보를 수정합니다."
    )
    @ApiResponse(responseCode = "200", description = "운영진 정보 수정 성공")
    @PutMapping("/{id}")
    public ResponseEntity<DataResponse<StaffResponse>> updateStaff(@PathVariable Long id, @RequestBody StaffRequest request) {
        StaffResponse response = staffService.updateStaff(id, request);
        return ResponseEntity.ok(DataResponse.from(response));
    }
}