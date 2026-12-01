package cl.jscarrera.taller.vehicle;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import cl.jscarrera.taller.common.ConflictException;

class VehicleCatalogServiceTest {
    private final VehicleBrandRepository brands = mock(VehicleBrandRepository.class);
    private final VehicleModelRepository models = mock(VehicleModelRepository.class);
    private final VehicleCatalogService service = new VehicleCatalogService(brands, models);

    @Test
    void rejectsDuplicateBrandIgnoringCase() {
        when(brands.existsByNameIgnoreCaseAndIdNot("toyota", 0L)).thenReturn(true);

        assertThatThrownBy(() -> service.createBrand(" toyota ")).isInstanceOf(ConflictException.class);
        verify(brands, never()).save(any());
    }

    @Test
    void rejectsDuplicateModelWithinBrand() {
        when(brands.findById(1L)).thenReturn(Optional.of(new VehicleBrand("Toyota")));
        when(models.existsByBrandIdAndNameIgnoreCaseAndIdNot(1L, "Yaris", 0L)).thenReturn(true);

        assertThatThrownBy(() -> service.createModel(1L, "Yaris")).isInstanceOf(ConflictException.class);
    }

    @Test
    void togglesModelActiveFlag() {
        VehicleModel m = new VehicleModel(1L, "Yaris");
        when(models.findById(5L)).thenReturn(Optional.of(m));

        assertThat(service.setModelActive(5L, false).active()).isFalse();
        assertThat(m.isActive()).isFalse();
    }
}
