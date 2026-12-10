package com.servicesphere.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.servicesphere.entity.ServiceProvider;
import com.servicesphere.repository.ServiceCategoryRepository;
import com.servicesphere.repository.ServiceProviderRepository;

@ExtendWith(MockitoExtension.class)
class ServiceProviderSearchTest {
    @Mock private ServiceProviderRepository providerRepository;
    @Mock private ServiceCategoryRepository categoryRepository;
    @InjectMocks private ServiceProviderService providerService;

    @Test
    void normalizesAreaAndDelegatesAllFiltersAndPagination() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<ServiceProvider> expected = new PageImpl<>(List.of(new ServiceProvider()));
        BigDecimal minimum = new BigDecimal("100.00");
        BigDecimal maximum = new BigDecimal("500.00");
        when(providerRepository.searchVerifiedProviders("Guntur", 4L, minimum, maximum, true, pageable))
                .thenReturn(expected);

        Page<ServiceProvider> result = providerService.searchVerifiedProviders(
                " Guntur ", 4L, minimum, maximum, true, pageable);

        assertSame(expected, result);
        verify(providerRepository).searchVerifiedProviders("Guntur", 4L, minimum, maximum, true, pageable);
    }

    @Test
    void convertsBlankAreaToNoAreaFilter() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(providerRepository.searchVerifiedProviders(null, null, null, null, null, pageable))
                .thenReturn(Page.empty(pageable));

        Page<ServiceProvider> result = providerService.searchVerifiedProviders(
                "   ", null, null, null, null, pageable);

        assertTrue(result.isEmpty());
    }

    @Test
    void rejectsNegativeMinimumRate() {
        assertThrows(IllegalArgumentException.class, () ->
                providerService.searchVerifiedProviders(
                        null, null, new BigDecimal("-1"), null, null, PageRequest.of(0, 10)));
        verifyNoInteractions(providerRepository);
    }

    @Test
    void rejectsMinimumRateAboveMaximumRate() {
        assertThrows(IllegalArgumentException.class, () ->
                providerService.searchVerifiedProviders(
                        null, null, new BigDecimal("600"), new BigDecimal("500"),
                        null, PageRequest.of(0, 10)));
        verifyNoInteractions(providerRepository);
    }
}
