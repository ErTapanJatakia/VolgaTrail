package com.volgatrail.app

data class DestinationGuide(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val regionRu: String,
    val regionEn: String,
    val summaryRu: String,
    val summaryEn: String,
    val highlightsRu: List<String>,
    val highlightsEn: List<String>,
    val tipsRu: String,
    val tipsEn: String
) {
    fun matches(query: String): Boolean {
        val normalized = query.trim()
        if (normalized.isEmpty()) return true
        return listOf(nameRu, nameEn, regionRu, regionEn).any { it.contains(normalized, ignoreCase = true) }
    }
}

object DestinationGuides {
    val all: List<DestinationGuide> = listOf(
        DestinationGuide(
            "moscow", "Москва", "Moscow", "Центральная Россия", "Central Russia",
            "Столица с историческими кварталами, музеями, парками и насыщенной городской жизнью.",
            "The capital offers historic districts, museums, parks and a rich urban scene.",
            listOf("Красная площадь и Кремль", "Третьяковская галерея", "Парк Горького"),
            listOf("Red Square and the Kremlin", "The Tretyakov Gallery", "Gorky Park"),
            "Заранее сгруппируйте места по районам: расстояния между достопримечательностями могут быть значительными.",
            "Group sights by neighbourhood before setting out; distances between attractions can be substantial."
        ),
        DestinationGuide(
            "saint-petersburg", "Санкт-Петербург", "Saint Petersburg", "Северо-Запад России", "Northwestern Russia",
            "Город дворцов, каналов, островов и выразительной архитектуры на берегах Невы.",
            "A city of palaces, canals, islands and distinctive architecture along the Neva.",
            listOf("Эрмитаж и Дворцовая площадь", "Петропавловская крепость", "Невский проспект"),
            listOf("The Hermitage and Palace Square", "Peter and Paul Fortress", "Nevsky Prospekt"),
            "Оставьте запас времени на прогулки и проверяйте сезонный режим музеев отдельно перед посещением.",
            "Leave time for walking and check seasonal museum schedules before visiting."
        ),
        DestinationGuide(
            "kazan", "Казань", "Kazan", "Республика Татарстан", "Republic of Tatarstan",
            "Город на Волге, где соседствуют татарские и русские культурные традиции.",
            "A Volga city where Tatar and Russian cultural traditions meet.",
            listOf("Казанский Кремль", "Улица Баумана", "Центр семьи «Казан»"),
            listOf("Kazan Kremlin", "Bauman Street", "Kazan Family Center"),
            "Попробуйте местную кухню и предусмотрите время для прогулки по набережной Казанки.",
            "Try local cuisine and make time for a walk along the Kazanka embankment."
        ),
        DestinationGuide(
            "nizhny-novgorod", "Нижний Новгород", "Nizhny Novgorod", "Приволжский федеральный округ", "Volga Federal District",
            "Исторический город у слияния Оки и Волги с панорамными видами и старинными улицами.",
            "A historic city at the meeting of the Oka and Volga, with sweeping views and old streets.",
            listOf("Нижегородский кремль", "Большая Покровская улица", "Чкаловская лестница"),
            listOf("Nizhny Novgorod Kremlin", "Bolshaya Pokrovskaya Street", "Chkalov Staircase"),
            "Для видовых точек заложите время на подъёмы и прогулки; удобную обувь лучше не забывать.",
            "Allow time for slopes and viewpoints; comfortable walking shoes are useful."
        ),
        DestinationGuide(
            "yekaterinburg", "Екатеринбург", "Yekaterinburg", "Урал", "Ural region",
            "Крупный уральский город с конструктивистской архитектурой, музеями и близостью к природе.",
            "A major Ural city known for constructivist architecture, museums and access to nature.",
            listOf("Плотинка и городской пруд", "Ельцин Центр", "Граница Европы и Азии"),
            listOf("Plotinka and the City Pond", "Yeltsin Center", "Europe–Asia boundary monument"),
            "Городские маршруты удобно сочетать с отдельной поездкой к природным достопримечательностям области.",
            "Combine city walks with a separate day trip to natural sights in the surrounding region."
        ),
        DestinationGuide(
            "sochi", "Сочи", "Sochi", "Краснодарский край", "Krasnodar Krai",
            "Черноморский курорт с морскими прогулками, парками и горными маршрутами поблизости.",
            "A Black Sea resort with seaside walks, parks and mountain routes nearby.",
            listOf("Морской порт", "Дендрарий", "Красная Поляна"),
            listOf("Sea Port", "Sochi Arboretum", "Krasnaya Polyana"),
            "Планируйте морскую и горную части поездки отдельно: погода и время в пути могут различаться.",
            "Plan seaside and mountain days separately; weather and travel times can differ."
        ),
        DestinationGuide(
            "kaliningrad", "Калининград", "Kaliningrad", "Калининградская область", "Kaliningrad Oblast",
            "Балтийский город с прусским историческим наследием, музеями и маршрутами к побережью.",
            "A Baltic city with Prussian heritage, museums and routes towards the coast.",
            listOf("Остров Канта и Кафедральный собор", "Музей Мирового океана", "Куршская коса"),
            listOf("Kant Island and the Cathedral", "Museum of the World Ocean", "Curonian Spit"),
            "Для поездок за пределы города заранее проверьте транспорт и действующие правила посещения природных территорий.",
            "For trips beyond the city, check transport and current access rules for protected natural areas."
        )
    )
}
