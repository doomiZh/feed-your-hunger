package com.feedyourhunger.backend.shop;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ShopLogoService {

    private static final String PUBLIC_PATH = "/img/comercios/";
    private static final String FOLDER = "comercios";
    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int HEADER_LENGTH = 12;
    private static final String INVALID_IMAGE =
            "Sube una imagen PNG, JPG o WebP de 2 MB como máximo.";
    private static final String SHOP_CLOSED =
            "Este comercio está dado de baja y no se puede editar.";
    private static final String STORAGE_FAILED =
            "No se pudo guardar el logo. Inténtalo de nuevo.";

    private final ShopRepository shopRepository;
    private final ShopService shopService;
    private final Path imagesDirectory;

    public ShopLogoService(ShopRepository shopRepository,
                           ShopService shopService,
                           @Value("${app.images.dir}") String imagesDirectory) {
        this.shopRepository = shopRepository;
        this.shopService = shopService;
        this.imagesDirectory = Path.of(imagesDirectory).toAbsolutePath().normalize();
    }

    @Transactional
    public ShopDetailResponse replaceLogo(Long id, MultipartFile file) {
        Shop shop = shopRepository.findById(id).orElseThrow(() -> new ShopNotFoundException(id));
        if (shop.getStatus() == ShopStatus.BAJA) {
            throw new ShopStateException(SHOP_CLOSED);
        }
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new InvalidLogoException(INVALID_IMAGE);
        }

        ImageType type = detectType(file);
        String storedName = UUID.randomUUID() + "." + type.extension();
        store(file, storedName);
        deletePreviousLogo(shop.getLogoUrl());
        shop.updateLogoUrl(PUBLIC_PATH + storedName);

        return shopService.findById(id);
    }

    private ImageType detectType(MultipartFile file) {
        byte[] header = new byte[HEADER_LENGTH];
        try (InputStream input = file.getInputStream()) {
            int read = input.readNBytes(header, 0, HEADER_LENGTH);
            if (read < HEADER_LENGTH) {
                throw new InvalidLogoException(INVALID_IMAGE);
            }
        } catch (IOException exception) {
            throw new InvalidLogoException(INVALID_IMAGE);
        }
        ImageType type = ImageType.detect(header);
        if (type == null) {
            throw new InvalidLogoException(INVALID_IMAGE);
        }
        return type;
    }

    private void store(MultipartFile file, String storedName) {
        Path folder = imagesDirectory.resolve(FOLDER);
        try {
            Files.createDirectories(folder);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, folder.resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new LogoStorageException(STORAGE_FAILED, exception);
        }
    }

    private void deletePreviousLogo(String logoUrl) {
        if (logoUrl == null || !logoUrl.startsWith(PUBLIC_PATH)) {
            return;
        }
        String name = logoUrl.substring(PUBLIC_PATH.length());
        if (name.isBlank() || name.contains("/") || name.contains("\\")) {
            return;
        }
        try {
            Files.deleteIfExists(imagesDirectory.resolve(FOLDER).resolve(name));
        } catch (IOException exception) {
            return;
        }
    }
}
