package com.ethica.marketplace.util;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nigerian states (36 states + FCT Abuja) and their major cities/towns for address dropdowns.
 */
public final class NigeriaLocations {

    public static final Map<String, List<String>> STATE_CITIES;
    public static final List<String> STATES;

    static {
        Map<String, List<String>> m = new LinkedHashMap<>();
        m.put("Abia", List.of("Aba", "Umuahia", "Ohafia", "Arochukwu", "Bende", "Isiala Ngwa", "Ukwa"));
        m.put("Adamawa", List.of("Yola", "Jimeta", "Mubi", "Numan", "Ganye", "Gombi", "Michika"));
        m.put("Akwa Ibom", List.of("Uyo", "Eket", "Ikot Ekpene", "Oron", "Abak", "Etinan", "Ikot Abasi"));
        m.put("Anambra", List.of("Awka", "Onitsha", "Nnewi", "Ekwulobia", "Ihiala", "Ogidi", "Nkpor"));
        m.put("Bauchi", List.of("Bauchi", "Azare", "Misau", "Jama'are", "Katagum", "Ningin", "Tafawa Balewa"));
        m.put("Bayelsa", List.of("Yenagoa", "Brass", "Ogbia", "Sagbama", "Nembe", "Ekeremor", "Kaiama"));
        m.put("Benue", List.of("Makurdi", "Gboko", "Otukpo", "Katsina-Ala", "Vandeikya", "Oju", "Adikpo"));
        m.put("Borno", List.of("Maiduguri", "Biu", "Bama", "Dikwa", "Gwoza", "Konduga", "Monguno"));
        m.put("Cross River", List.of("Calabar", "Ikom", "Ogoja", "Obudu", "Ugep", "Akamkpa", "Odukpani"));
        m.put("Delta", List.of("Asaba", "Warri", "Sapele", "Ughelli", "Agbor", "Abraka", "Effurun", "Ozoro"));
        m.put("Ebonyi", List.of("Abakaliki", "Afikpo", "Onueke", "Ezza", "Ishielu", "Ohaukwu", "Ikwo"));
        m.put("Edo", List.of("Benin City", "Auchi", "Ekpoma", "Uromi", "Irrua", "Igarra", "Sabongidda-Ora"));
        m.put("Ekiti", List.of("Ado-Ekiti", "Ikere-Ekiti", "Ikole-Ekiti", "Ijero-Ekiti", "Ise-Ekiti", "Oye-Ekiti", "Aramoko"));
        m.put("Enugu", List.of("Enugu", "Nsukka", "Agbani", "Awgu", "Oji River", "Udi", "9th Mile"));
        m.put("FCT (Abuja)", List.of("Abuja", "Garki", "Wuse", "Maitama", "Asokoro", "Gwarinpa", "Kubwa", "Lugbe", "Karu", "Nyanya", "Bwari", "Gwagwalada", "Kuje"));
        m.put("Gombe", List.of("Gombe", "Kaltungo", "Billiri", "Bajoga", "Dukku", "Nafada", "Deba"));
        m.put("Imo", List.of("Owerri", "Orlu", "Okigwe", "Oguta", "Mbaise", "Nkwerre", "Mgbidi"));
        m.put("Jigawa", List.of("Dutse", "Hadejia", "Gumel", "Kazaure", "Birnin Kudu", "Ringim", "Babura"));
        m.put("Kaduna", List.of("Kaduna", "Zaria", "Kafanchan", "Kagoro", "Zonkwa", "Birnin Gwari", "Saminaka"));
        m.put("Kano", List.of("Kano", "Wudil", "Gwarzo", "Bichi", "Rano", "Dambatta", "Tudun Wada"));
        m.put("Katsina", List.of("Katsina", "Daura", "Funtua", "Malumfashi", "Kankia", "Dutsin-Ma", "Bakori"));
        m.put("Kebbi", List.of("Birnin Kebbi", "Argungu", "Yauri", "Zuru", "Jega", "Kamba", "Bunza"));
        m.put("Kogi", List.of("Lokoja", "Okene", "Kabba", "Idah", "Ankpa", "Dekina", "Ajaokuta"));
        m.put("Kwara", List.of("Ilorin", "Offa", "Omu-Aran", "Jebba", "Lafiagi", "Pategi", "Kaiama"));
        m.put("Lagos", List.of("Ikeja", "Victoria Island", "Lekki", "Ikoyi", "Surulere", "Yaba", "Ajah", "Ikorodu", "Badagry", "Epe", "Festac", "Apapa", "Agege", "Mushin", "Oshodi", "Gbagada", "Magodo", "Ojodu"));
        m.put("Nasarawa", List.of("Lafia", "Keffi", "Akwanga", "Karu", "Nasarawa", "Doma", "Wamba"));
        m.put("Niger", List.of("Minna", "Suleja", "Bida", "Kontagora", "New Bussa", "Mokwa", "Lapai"));
        m.put("Ogun", List.of("Abeokuta", "Ijebu-Ode", "Sagamu", "Ota", "Ilaro", "Sango Ota", "Mowe", "Ibafo"));
        m.put("Ondo", List.of("Akure", "Ondo", "Owo", "Ikare-Akoko", "Okitipupa", "Ore", "Idanre"));
        m.put("Osun", List.of("Osogbo", "Ile-Ife", "Ilesa", "Ede", "Iwo", "Ikirun", "Ejigbo"));
        m.put("Oyo", List.of("Ibadan", "Ogbomoso", "Oyo", "Iseyin", "Saki", "Eruwa", "Igboho"));
        m.put("Plateau", List.of("Jos", "Bukuru", "Pankshin", "Shendam", "Langtang", "Barkin Ladi", "Mangu"));
        m.put("Rivers", List.of("Port Harcourt", "Obio-Akpor", "Bonny", "Eleme", "Okrika", "Ahoada", "Omoku", "Bori"));
        m.put("Sokoto", List.of("Sokoto", "Tambuwal", "Wurno", "Bodinga", "Gwadabawa", "Illela", "Yabo"));
        m.put("Taraba", List.of("Jalingo", "Wukari", "Takum", "Bali", "Gembu", "Ibi", "Zing"));
        m.put("Yobe", List.of("Damaturu", "Potiskum", "Gashua", "Nguru", "Geidam", "Buni Yadi", "Fika"));
        m.put("Zamfara", List.of("Gusau", "Kaura Namoda", "Talata Mafara", "Anka", "Gummi", "Bakura", "Maru"));

        STATE_CITIES = Map.copyOf(m);
        STATES = List.copyOf(m.keySet());
    }

    public static List<String> getCities(String state) {
        if (state == null || state.isBlank()) {
            return List.of();
        }
        String trimmed = state.trim();
        for (Map.Entry<String, List<String>> entry : STATE_CITIES.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(trimmed)) {
                return entry.getValue();
            }
        }
        return List.of();
    }

    private NigeriaLocations() { }
}
