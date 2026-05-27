package cotato.backend.domain.applicant.dao;

import cotato.backend.domain.applicant.entity.ApplicantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ApplicantRepository extends JpaRepository<ApplicantEntity, Long> {

    // 전화번호 중복 확인
    Optional<ApplicantEntity> findByPhoneNumber(String phoneNumber);
}