package dev.ivfrost.hydro_backend.devices;

import java.util.List;

public interface DeviceSkuProvider {

  List<SkuInfo> listSkus();
}
