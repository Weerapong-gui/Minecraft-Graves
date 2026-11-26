package th.park.graves;

/** Thai names for the default worlds, for the guide. */
final class Names {
    private Names() {}

    static String world(String name) {
        if (name.endsWith("_nether")) return "เนเธอร์";
        if (name.endsWith("_the_end")) return "ดิเอนด์";
        if (name.equals("world")) return "โลกปกติ";
        return name;
    }
}
