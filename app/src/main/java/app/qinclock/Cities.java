package app.qinclock;

/** Small curated zone list: {display name, tz database id}. */
final class Cities {
    private Cities() {}

    static final String[][] ALL = {
            {"Honolulu", "Pacific/Honolulu"}, {"Anchorage", "America/Anchorage"},
            {"Los Angeles", "America/Los_Angeles"}, {"Denver", "America/Denver"},
            {"Chicago", "America/Chicago"}, {"Mexico City", "America/Mexico_City"},
            {"New York", "America/New_York"}, {"Toronto", "America/Toronto"},
            {"Bogota", "America/Bogota"}, {"Lima", "America/Lima"},
            {"Caracas", "America/Caracas"}, {"Halifax", "America/Halifax"},
            {"Santiago", "America/Santiago"}, {"Sao Paulo", "America/Sao_Paulo"},
            {"Buenos Aires", "America/Argentina/Buenos_Aires"},
            {"Reykjavik", "Atlantic/Reykjavik"}, {"UTC", "UTC"},
            {"London", "Europe/London"}, {"Dublin", "Europe/Dublin"},
            {"Lisbon", "Europe/Lisbon"}, {"Casablanca", "Africa/Casablanca"},
            {"Lagos", "Africa/Lagos"}, {"Paris", "Europe/Paris"},
            {"Berlin", "Europe/Berlin"}, {"Madrid", "Europe/Madrid"},
            {"Rome", "Europe/Rome"}, {"Amsterdam", "Europe/Amsterdam"},
            {"Stockholm", "Europe/Stockholm"}, {"Warsaw", "Europe/Warsaw"},
            {"Athens", "Europe/Athens"}, {"Helsinki", "Europe/Helsinki"},
            {"Istanbul", "Europe/Istanbul"}, {"Cairo", "Africa/Cairo"},
            {"Johannesburg", "Africa/Johannesburg"}, {"Nairobi", "Africa/Nairobi"},
            {"Jerusalem", "Asia/Jerusalem"}, {"Riyadh", "Asia/Riyadh"},
            {"Baghdad", "Asia/Baghdad"}, {"Moscow", "Europe/Moscow"},
            {"Tehran", "Asia/Tehran"}, {"Dubai", "Asia/Dubai"},
            {"Kabul", "Asia/Kabul"}, {"Karachi", "Asia/Karachi"},
            {"Tashkent", "Asia/Tashkent"}, {"Kolkata", "Asia/Kolkata"},
            {"Kathmandu", "Asia/Kathmandu"}, {"Dhaka", "Asia/Dhaka"},
            {"Colombo", "Asia/Colombo"}, {"Yangon", "Asia/Yangon"},
            {"Bangkok", "Asia/Bangkok"}, {"Jakarta", "Asia/Jakarta"},
            {"Ho Chi Minh", "Asia/Ho_Chi_Minh"}, {"Singapore", "Asia/Singapore"},
            {"Kuala Lumpur", "Asia/Kuala_Lumpur"}, {"Hong Kong", "Asia/Hong_Kong"},
            {"Shanghai", "Asia/Shanghai"}, {"Taipei", "Asia/Taipei"},
            {"Manila", "Asia/Manila"}, {"Perth", "Australia/Perth"},
            {"Seoul", "Asia/Seoul"}, {"Tokyo", "Asia/Tokyo"},
            {"Adelaide", "Australia/Adelaide"}, {"Darwin", "Australia/Darwin"},
            {"Brisbane", "Australia/Brisbane"}, {"Sydney", "Australia/Sydney"},
            {"Guam", "Pacific/Guam"}, {"Auckland", "Pacific/Auckland"},
            {"Fiji", "Pacific/Fiji"},
    };

    static String nameOf(String id) {
        for (String[] c : ALL) if (c[1].equals(id)) return c[0];
        int slash = id.lastIndexOf('/');
        return (slash >= 0 ? id.substring(slash + 1) : id).replace('_', ' ');
    }
}
