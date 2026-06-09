package com.moveplaykids.ui.screens.explore

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.moveplaykids.domain.model.ObjectEntry
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ObjectRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val objects: List<ObjectEntry> by lazy { loadObjects() }

    private val byLabelEn: Map<String, ObjectEntry> by lazy {
        objects.associateBy { it.labelEn.lowercase() }
    }

    private val byLabelTr: Map<String, ObjectEntry> by lazy {
        objects.associateBy { it.labelTr.lowercase() }
    }

    private val labelAliases: Map<String, String> = mapOf(
        "purse" to "wallet",
        "pouch" to "wallet",
        "billfold" to "wallet",
        "cellular telephone" to "cell phone",
        "mobile phone" to "cell phone",
        "smartphone" to "cell phone",
        "iphone" to "cell phone",
        "ipod" to "cell phone",
        "binder" to "book",
        "comic book" to "book",
        "rubber eraser" to "eraser",
        "felt-tip pen" to "marker",
        "tablet" to "tablet computer",
        "screen" to "monitor",
        "display" to "monitor",
        "earphone" to "headphones",
        "headphone" to "headphones",
        "loudspeaker" to "speaker",
        "power cord" to "cable",
        "charging cable" to "cable",
        "remote" to "remote control",
        "joystick" to "game controller",
        "controller" to "game controller",
        "mug" to "cup",
        "coffee mug" to "cup",
        "water bottle" to "bottle",
        "dish" to "plate",
        "dinner plate" to "plate",
        "soup bowl" to "bowl",
        "saucepan" to "pot",
        "teapot" to "kettle",
        "tap" to "faucet",
        "countertop" to "table",
        "counter" to "table",
        "desk" to "table",
        "couch" to "sofa",
        "cupboard" to "cabinet",
        "closet" to "wardrobe",
        "bookcase" to "shelf",
        "rug" to "carpet",
        "drape" to "curtain",
        "electric outlet" to "power outlet",
        "wall socket" to "power outlet",
        "soap dispenser" to "soap",
        "hairbrush" to "brush",
        "medicine" to "medicine bottle",
        "pill bottle" to "medicine bottle",
        "garbage can" to "trash can",
        "waste bin" to "trash can",
        "teddy" to "teddy bear",
        "plush" to "stuffed toy",
        "toy blocks" to "building blocks",
        "lego" to "building blocks",
        "train" to "toy train",
        "toy vehicle" to "toy car",
        "football" to "sports ball",
        "basketball" to "sports ball",
        "sneaker" to "shoe",
        "slippers" to "slipper",
        "trousers" to "pants",
        "jeans" to "pants",
        "coat" to "jacket",
        "mitten" to "glove",
        "sunglass" to "sunglasses",
        "spectacles" to "glasses",
        "paper napkin" to "napkin",
        "facial tissue" to "tissue",
        "kleenex" to "tissue",
        "wet tissue" to "wet wipe",
        "stool seat" to "stool",
        "side table" to "coffee table",
        "end table" to "coffee table",
        "bedside table" to "nightstand",
        "bedside cabinet" to "nightstand",
        "comforter" to "quilt",
        "duvet" to "quilt",
        "bed cover" to "duvet cover",
        "sheet" to "bed sheet",
        "cushion" to "floor cushion",
        "throw cushion" to "throw pillow",
        "coat hanger" to "hanger",
        "clothes hanger" to "hanger",
        "pullover" to "sweater",
        "jumper" to "sweater",
        "pyjama" to "pajamas",
        "winter hat" to "beanie",
        "overcoat" to "coat",
        "watch battery" to "button battery",
        "hairpin" to "hair clip",
        "barrette" to "hair clip",
        "elastic band" to "hair tie",
        "wristband" to "bracelet",
        "hand cream" to "cream",
        "sunblock" to "sunscreen",
        "hand sanitizer" to "hand sanitizer",
        "cotton" to "cotton ball",
        "adhesive bandage" to "bandage",
        "band-aid" to "bandage",
        "paper towel" to "paper towel",
        "washing powder" to "detergent",
        "cleanser" to "detergent",
        "sponge" to "dish sponge",
        "dishwashing liquid" to "dish soap",
        "laundry hamper" to "laundry basket",
        "clothes basket" to "laundry basket",
        "clothes peg" to "clothespin",
        "mop" to "mop",
        "pail" to "bucket",
        "dust pan" to "dustpan",
        "rag" to "cleaning cloth",
        "microfiber cloth" to "cleaning cloth",
        "washer" to "washing machine",
        "dish washer" to "dishwasher",
        "flat iron" to "iron",
        "hair drier" to "hair dryer",
        "blow dryer" to "hair dryer",
        "electric fan" to "fan",
        "aircon" to "air conditioner",
        "router" to "modem",
        "earbud case" to "earbud case",
        "usb stick" to "usb flash drive",
        "flash drive" to "usb flash drive",
        "calculator" to "calculator",
        "night lamp" to "night light",
        "alarm clock" to "alarm clock",
        "vacuum flask" to "thermos",
        "flask" to "thermos",
        "glass jar" to "jar",
        "container" to "food container",
        "storage container" to "food container",
        "serving tray" to "tray",
        "cheese grater" to "grater",
        "soup ladle" to "ladle",
        "colander" to "strainer",
        "sieve" to "strainer",
        "coffee pot" to "coffee pot",
        "drinking straw" to "straw",
        "icecream" to "ice cream",
        "cookie" to "biscuit",
        "cookies" to "biscuit",
        "cracker" to "cracker",
        "noodle" to "pasta",
        "noodles" to "pasta",
        "robot toy" to "toy robot",
        "marionette" to "puppet",
        "paintbrush" to "paint brush",
        "playdough" to "play dough",
        "kick scooter" to "scooter",
        "baby carriage" to "stroller",
        "pram" to "stroller"
    )

    /**
     * ML Kit Image Labeler'ın döndürdüğü etiketle eşleştir.
     * Labeler bazen çok kelimeli döndürür ("Computer mouse", "Cardboard box")
     * — her kelimeyi ayrı ayrı dene, sonra tam eşleşme dene.
     */
    fun findByLabelEn(rawLabel: String): ObjectEntry? {
        val label = rawLabel.lowercase().trim()

        // 1. Tam eşleşme
        byLabelEn[label]?.let { return it }

        labelAliases[label]?.let { alias ->
            byLabelEn[alias]?.let { return it }
        }

        labelAliases.forEach { (alias, target) ->
            if (label.contains(alias)) byLabelEn[target]?.let { return it }
        }

        // 2. Her entry'nin labelEn'i raw label'ın içinde mi? (partial match)
        objects.forEach { entry ->
            if (label.contains(entry.labelEn.lowercase())) return entry
        }

        // 3. Raw label, entry labelEn'i içeriyor mu? (ters partial)
        objects.forEach { entry ->
            if (entry.labelEn.lowercase().split(" ").any { word -> label.contains(word) && word.length > 3 }) {
                return entry
            }
        }

        return null
    }

    fun findByLabelTr(labelTr: String): ObjectEntry? {
        return byLabelTr[labelTr.lowercase().trim()]
    }

    fun getAll(): List<ObjectEntry> = objects

    private fun loadObjects(): List<ObjectEntry> = try {
        val json = context.assets.open("objects/objects.json")
            .bufferedReader()
            .use { it.readText() }
        val type = object : TypeToken<List<ObjectEntry>>() {}.type
        Gson().fromJson<List<ObjectEntry>>(json, type)
    } catch (e: Exception) {
        e.printStackTrace()
        emptyList()
    }
}
