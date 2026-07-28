package waliapi.xiaofuge.cn.infrastructure.adapter.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import waliapi.xiaofuge.cn.domain.security.adapter.port.ISecurityRepository;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.infrastructure.dao.ISecurityDao;
import waliapi.xiaofuge.cn.infrastructure.dao.po.SecurityFindingPO;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Repository
public class SecurityRepositoryImpl implements ISecurityRepository {

    private final ISecurityDao securityDao;

    public SecurityRepositoryImpl(ISecurityDao securityDao) {
        this.securityDao = securityDao;
    }

    @Override
    public void saveFindings(List<SecurityFindingEntity> findings) {
        if (findings == null || findings.isEmpty()) {
            return;
        }
        List<SecurityFindingPO> poList = findings.stream().map(this::toPO).collect(Collectors.toList());
        securityDao.insertFindings(poList);
    }

    @Override
    public List<SecurityFindingEntity> getFindingsByLogId(String logId) {
        return securityDao.getFindingsByLogId(logId).stream().map(this::toEntity).collect(Collectors.toList());
    }

    // ==================== Conversion ====================

    private SecurityFindingPO toPO(SecurityFindingEntity entity) {
        SecurityFindingPO po = new SecurityFindingPO();
        po.setId(entity.getId() != null ? entity.getId() : UUID.randomUUID().toString());
        po.setLogId(entity.getLogId());
        po.setPhase(entity.getPhase());
        po.setCategory(entity.getCategory());
        po.setRuleId(entity.getRuleId());
        po.setSeverity(entity.getSeverity());
        po.setTitle(entity.getTitle());
        po.setDescription(entity.getDescription());
        po.setLocation(entity.getLocation());
        po.setEvidenceMasked(entity.getEvidenceMasked());
        po.setEvidenceHash(entity.getEvidenceHash());
        po.setAction(entity.getAction());
        po.setCreatedAt(entity.getCreatedAt() != null ? entity.getCreatedAt() : OffsetDateTime.now().toString());
        return po;
    }

    private SecurityFindingEntity toEntity(SecurityFindingPO po) {
        return SecurityFindingEntity.builder()
                .id(po.getId())
                .logId(po.getLogId())
                .phase(po.getPhase())
                .category(po.getCategory())
                .ruleId(po.getRuleId())
                .severity(po.getSeverity())
                .title(po.getTitle())
                .description(po.getDescription())
                .location(po.getLocation())
                .evidenceMasked(po.getEvidenceMasked())
                .evidenceHash(po.getEvidenceHash())
                .action(po.getAction())
                .createdAt(po.getCreatedAt())
                .build();
    }
}
