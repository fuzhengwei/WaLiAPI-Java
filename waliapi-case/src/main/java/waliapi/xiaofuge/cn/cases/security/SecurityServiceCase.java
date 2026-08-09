package waliapi.xiaofuge.cn.cases.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import waliapi.xiaofuge.cn.api.ISecurityService;
import waliapi.xiaofuge.cn.api.dto.SecurityBuiltinRuleDTO;
import waliapi.xiaofuge.cn.api.dto.SecurityCustomRuleDTO;
import waliapi.xiaofuge.cn.api.dto.SecurityFindingDTO;
import waliapi.xiaofuge.cn.domain.security.adapter.repository.ISecurityRepository;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityBuiltinRuleEntity;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityCustomRuleEntity;
import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Slf4j
@Service
public class SecurityServiceCase implements ISecurityService {

    private final ISecurityRepository securityRepository;

    public SecurityServiceCase(ISecurityRepository securityRepository) {
        this.securityRepository = securityRepository;
    }

    @Override
    public List<SecurityBuiltinRuleDTO> listBuiltinRules() {
        return securityRepository.getAllBuiltinRules().stream()
                .map(this::toBuiltinDTO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean updateBuiltinRule(String id, Integer enabled, String severity) {
        return securityRepository.updateBuiltinRule(id, enabled, severity);
    }

    @Override
    public List<SecurityCustomRuleDTO> listCustomRules() {
        return securityRepository.getAllCustomRules().stream()
                .map(this::toCustomDTO)
                .collect(Collectors.toList());
    }

    @Override
    public SecurityCustomRuleDTO createCustomRule(SecurityCustomRuleDTO rule) {
        SecurityCustomRuleEntity entity = toCustomEntity(rule);
        SecurityCustomRuleEntity created = securityRepository.createCustomRule(entity);
        return toCustomDTO(created);
    }

    @Override
    public boolean updateCustomRule(String id, SecurityCustomRuleDTO rule) {
        SecurityCustomRuleEntity entity = toCustomEntity(rule);
        entity.setId(id);
        return securityRepository.updateCustomRule(entity);
    }

    @Override
    public boolean deleteCustomRule(String id) {
        return securityRepository.deleteCustomRule(id);
    }

    @Override
    public List<SecurityFindingDTO> listFindings(int page, int size) {
        int offset = (page - 1) * size;
        return securityRepository.getAllFindings(offset, size).stream()
                .map(this::toFindingDTO)
                .collect(Collectors.toList());
    }

    @Override
    public int countFindings() {
        return securityRepository.countFindings();
    }

    @Override
    public List<SecurityFindingDTO> getFindingsByLogId(String logId) {
        return securityRepository.getFindingsByLogId(logId).stream()
                .map(this::toFindingDTO)
                .collect(Collectors.toList());
    }

    // ==================== Conversion ====================

    private SecurityBuiltinRuleDTO toBuiltinDTO(SecurityBuiltinRuleEntity entity) {
        return SecurityBuiltinRuleDTO.builder()
                .id(entity.getId())
                .category(entity.getCategory())
                .ruleId(entity.getRuleId())
                .name(entity.getName())
                .description(entity.getDescription())
                .severity(entity.getSeverity())
                .pattern(entity.getPattern())
                .action(entity.getAction())
                .enabled(entity.getEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private SecurityCustomRuleDTO toCustomDTO(SecurityCustomRuleEntity entity) {
        return SecurityCustomRuleDTO.builder()
                .id(entity.getId())
                .category(entity.getCategory())
                .name(entity.getName())
                .description(entity.getDescription())
                .severity(entity.getSeverity())
                .pattern(entity.getPattern())
                .action(entity.getAction())
                .enabled(entity.getEnabled())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private SecurityCustomRuleEntity toCustomEntity(SecurityCustomRuleDTO dto) {
        return SecurityCustomRuleEntity.builder()
                .id(dto.getId())
                .category(dto.getCategory())
                .name(dto.getName())
                .description(dto.getDescription())
                .severity(dto.getSeverity())
                .pattern(dto.getPattern())
                .action(dto.getAction())
                .enabled(dto.getEnabled())
                .createdAt(dto.getCreatedAt())
                .updatedAt(dto.getUpdatedAt())
                .build();
    }

    private SecurityFindingDTO toFindingDTO(SecurityFindingEntity entity) {
        return SecurityFindingDTO.builder()
                .id(entity.getId())
                .logId(entity.getLogId())
                .phase(entity.getPhase())
                .category(entity.getCategory())
                .ruleId(entity.getRuleId())
                .severity(entity.getSeverity())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .location(entity.getLocation())
                .evidenceMasked(entity.getEvidenceMasked())
                .evidenceHash(entity.getEvidenceHash())
                .action(entity.getAction())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
