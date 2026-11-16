package cl.jscarrera.taller.role.service;

import cl.jscarrera.taller.auth.dto.RoleDTO;
import cl.jscarrera.taller.auth.entity.Role;
import cl.jscarrera.taller.auth.repository.RoleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RoleService {
    @Autowired
    private RoleRepository roleRepository;

    @Transactional(readOnly = true)
    public List<RoleDTO> getAllRoles() {
        return roleRepository.findAll().stream()
            .map(this::toDTO)
            .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoleDTO getRoleById(Long id) {
        return roleRepository.findById(id)
            .map(this::toDTO)
            .orElseThrow(() -> new RuntimeException("Role not found"));
    }

    @Transactional(readOnly = true)
    public RoleDTO getRoleByCode(String code) {
        return roleRepository.findByCode(code)
            .map(this::toDTO)
            .orElseThrow(() -> new RuntimeException("Role not found"));
    }

    @Transactional
    public RoleDTO createRole(RoleDTO dto) {
        if (roleRepository.existsByCode(dto.getCode())) {
            throw new RuntimeException("Role code already exists");
        }
        Role role = Role.builder()
            .code(dto.getCode())
            .name(dto.getName())
            .description(dto.getDescription())
            .build();
        Role saved = roleRepository.save(role);
        return toDTO(saved);
    }

    @Transactional
    public RoleDTO updateRole(Long id, RoleDTO dto) {
        Role role = roleRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Role not found"));
        role.setName(dto.getName());
        role.setDescription(dto.getDescription());
        Role updated = roleRepository.save(role);
        return toDTO(updated);
    }

    @Transactional
    public void deleteRole(Long id) {
        Role role = roleRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Role not found"));
        roleRepository.delete(role);
        log.info("Role deleted: {}", id);
    }

    private RoleDTO toDTO(Role role) {
        return RoleDTO.builder()
            .id(role.getId())
            .code(role.getCode())
            .name(role.getName())
            .description(role.getDescription())
            .build();
    }
}

