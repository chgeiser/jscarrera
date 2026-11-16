package cl.jscarrera.taller.permission.service;

import cl.jscarrera.taller.auth.entity.Permission;
import cl.jscarrera.taller.auth.repository.PermissionRepository;
import cl.jscarrera.taller.permission.dto.PermissionDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PermissionService {
    @Autowired
    private PermissionRepository permissionRepository;

    @Transactional(readOnly = true)
    public List<PermissionDTO> getAllPermissions() {
        return permissionRepository.findAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PermissionDTO getPermissionById(Long id) {
        return permissionRepository.findById(id)
            .map(this::toDTO)
            .orElseThrow(() -> new RuntimeException("Permission not found"));
    }

    @Transactional(readOnly = true)
    public PermissionDTO getPermissionByCode(String code) {
        return permissionRepository.findByCode(code)
            .map(this::toDTO)
            .orElseThrow(() -> new RuntimeException("Permission not found"));
    }

    @Transactional
    public PermissionDTO createPermission(PermissionDTO dto) {
        if (permissionRepository.existsByCode(dto.getCode())) {
            throw new RuntimeException("Permission code already exists");
        }
        Permission permission = Permission.builder()
            .code(dto.getCode())
            .name(dto.getName())
            .description(dto.getDescription())
            .build();
        Permission saved = permissionRepository.save(permission);
        return toDTO(saved);
    }

    @Transactional
    public PermissionDTO updatePermission(Long id, PermissionDTO dto) {
        Permission permission = permissionRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Permission not found"));
        permission.setName(dto.getName());
        permission.setDescription(dto.getDescription());
        Permission updated = permissionRepository.save(permission);
        return toDTO(updated);
    }

    @Transactional
    public void deletePermission(Long id) {
        Permission permission = permissionRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Permission not found"));
        permissionRepository.delete(permission);
        log.info("Permission deleted: {}", id);
    }

    private PermissionDTO toDTO(Permission permission) {
        return PermissionDTO.builder()
            .id(permission.getId())
            .code(permission.getCode())
            .name(permission.getName())
            .description(permission.getDescription())
            .build();
    }
}
