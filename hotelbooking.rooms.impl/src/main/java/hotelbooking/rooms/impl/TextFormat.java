package hotelbooking.rooms.impl;

/**
 * Names and addresses are saved without spaces around them and start with a capital letter.
 */
final class TextFormat {

    private TextFormat() {
    }

    static String capitalise(String text) {
        String trimmed = text.trim();
        return trimmed.isEmpty() ? trimmed : Character.toUpperCase(trimmed.charAt(0)) + trimmed.substring(1);
    }

}
