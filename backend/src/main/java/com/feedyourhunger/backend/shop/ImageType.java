package com.feedyourhunger.backend.shop;

public enum ImageType {

    PNG("png"),
    JPG("jpg"),
    WEBP("webp");

    private final String extension;

    ImageType(String extension) {
        this.extension = extension;
    }

    public String extension() {
        return extension;
    }

    public static ImageType detect(byte[] header) {
        if (startsWith(header, new int[] {0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) {
            return PNG;
        }
        if (startsWith(header, new int[] {0xFF, 0xD8, 0xFF})) {
            return JPG;
        }
        if (startsWith(header, new int[] {0x52, 0x49, 0x46, 0x46})
                && header.length >= 12
                && (header[8] & 0xFF) == 0x57
                && (header[9] & 0xFF) == 0x45
                && (header[10] & 0xFF) == 0x42
                && (header[11] & 0xFF) == 0x50) {
            return WEBP;
        }
        return null;
    }

    private static boolean startsWith(byte[] header, int[] signature) {
        if (header.length < signature.length) {
            return false;
        }
        for (int index = 0; index < signature.length; index++) {
            if ((header[index] & 0xFF) != signature[index]) {
                return false;
            }
        }
        return true;
    }
}
