package dev.ivfrost.hydro_backend.devices.internal;

import dev.ivfrost.hydro_backend.devices.DeviceSkuProvider;
import dev.ivfrost.hydro_backend.devices.SkuInfo;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeviceSkuProviderImpl implements DeviceSkuProvider {

  private final DeviceSkuRepository deviceSkuRepository;

  @Override
  public List<SkuInfo> listSkus() {
    return deviceSkuRepository.findAll().stream()
        .map(sku -> new SkuInfo(sku.getCode(), sku.getDisplayName()))
        .sorted((a, b) -> a.code().compareTo(b.code()))
        .toList();
  }
}
