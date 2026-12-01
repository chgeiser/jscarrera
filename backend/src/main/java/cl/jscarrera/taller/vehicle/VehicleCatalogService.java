package cl.jscarrera.taller.vehicle;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.jscarrera.taller.common.ConflictException;
import cl.jscarrera.taller.common.NotFoundException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class VehicleCatalogService {
    public record Item(Long id, String name, boolean active) {}

    private final VehicleBrandRepository brands;
    private final VehicleModelRepository models;

    @Transactional(readOnly = true)
    public List<Item> listBrands(boolean activeOnly) {
        var list = activeOnly ? brands.findByActiveTrueOrderByNameAsc() : brands.findAllByOrderByNameAsc();
        return list.stream().map(this::toItem).toList();
    }

    @Transactional(readOnly = true)
    public List<Item> listModels(Long brandId, boolean activeOnly) {
        findBrand(brandId);
        var list = activeOnly
                ? models.findByBrandIdAndActiveTrueOrderByNameAsc(brandId)
                : models.findByBrandIdOrderByNameAsc(brandId);
        return list.stream().map(this::toItem).toList();
    }

    public Item createBrand(String name) {
        String n = name.trim();
        checkBrandName(n, 0L);
        return toItem(brands.save(new VehicleBrand(n)));
    }

    public Item renameBrand(Long id, String name) {
        VehicleBrand b = findBrand(id);
        String n = name.trim();
        checkBrandName(n, id);
        b.setName(n);
        return toItem(b);
    }

    public Item setBrandActive(Long id, boolean active) {
        VehicleBrand b = findBrand(id);
        b.setActive(active);
        return toItem(b);
    }

    public Item createModel(Long brandId, String name) {
        findBrand(brandId);
        String n = name.trim();
        checkModelName(brandId, n, 0L);
        return toItem(models.save(new VehicleModel(brandId, n)));
    }

    public Item renameModel(Long id, String name) {
        VehicleModel m = findModel(id);
        String n = name.trim();
        checkModelName(m.getBrandId(), n, id);
        m.setName(n);
        return toItem(m);
    }

    public Item setModelActive(Long id, boolean active) {
        VehicleModel m = findModel(id);
        m.setActive(active);
        return toItem(m);
    }

    private void checkBrandName(String name, Long selfId) {
        if (brands.existsByNameIgnoreCaseAndIdNot(name, selfId)) {
            throw new ConflictException("La marca ya existe");
        }
    }

    private void checkModelName(Long brandId, String name, Long selfId) {
        if (models.existsByBrandIdAndNameIgnoreCaseAndIdNot(brandId, name, selfId)) {
            throw new ConflictException("El modelo ya existe en esa marca");
        }
    }

    private VehicleBrand findBrand(Long id) {
        return brands.findById(id).orElseThrow(() -> new NotFoundException("Marca no encontrada"));
    }

    private VehicleModel findModel(Long id) {
        return models.findById(id).orElseThrow(() -> new NotFoundException("Modelo no encontrado"));
    }

    private Item toItem(VehicleBrand b) {
        return new Item(b.getId(), b.getName(), b.isActive());
    }

    private Item toItem(VehicleModel m) {
        return new Item(m.getId(), m.getName(), m.isActive());
    }
}
