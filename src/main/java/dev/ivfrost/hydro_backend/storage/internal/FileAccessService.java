package dev.ivfrost.hydro_backend.storage.internal;

import dev.ivfrost.hydro_backend.devices.UserDeviceProvider;
import dev.ivfrost.hydro_backend.users.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FileAccessService {

  private final UserDeviceProvider userDeviceProvider;

  public void assertCanRead(AuthenticatedUser user, String objectKey) {
    if (user.roles().contains("ADMIN")) {
      return;
    }
    if (objectKey.startsWith("users/")) {
      String rest = objectKey.substring("users/".length());
      String id = rest.split("/", 2)[0];
      if (id.equals(user.id().toString())) {
        return;
      }
    } else if (objectKey.startsWith("areas/")) {
      String rest = objectKey.substring("areas/".length());
      String id = rest.split("/", 2)[0];
      try {
        if (userDeviceProvider.ownsDeviceId(user.id(), Long.parseLong(id))) {
          return;
        }
      } catch (NumberFormatException ignored) {
        // Fall through to deny.
      }
    }
    throw new AccessDeniedException("Object is not accessible to this user");
  }
}
