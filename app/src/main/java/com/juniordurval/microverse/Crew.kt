package com.juniordurval.microverse

import kotlin.random.Random

/**
 * LIRA, oficial de navegacion y ciencia. Viaja contigo, te llama capitan, te
 * avisa de lo que pasa y te explica el universo real que hay detras de cada
 * region del juego. Los datos son de astronomia de verdad.
 *
 * Las frases llevan tildes a proposito: el motor de voz las necesita para
 * acentuar bien ("capitán", no "capitan").
 */
object Crew {

    const val NAME = "LIRA"
    const val ROLE = "navegación"

    fun saludo(hour: Int): String = when (hour) {
        in 5..11 -> "Buenos días, capitán. Lira al habla, su oficial de navegación. Cuando quiera, despegamos."
        in 12..18 -> "Buenas tardes, capitán. Lira en el puente. La nave está lista para salir."
        else -> "Buenas noches, capitán. Lira al habla. Noche perfecta para mirar estrellas... y comérselas."
    }

    const val enLinea = "Lira en el puente, capitán. Le iré contando todo lo que veamos."

    val inicio = arrayOf(
        "Sistemas en línea, capitán. Somos apenas una roca, pero así empezó cada planeta del universo.",
        "Despegamos, capitán. Absorba lo pequeño y esquive lo grande. Yo vigilo el radar.",
        "Lira en el puente. Rumbo: crecer. Le iré contando lo que encontremos ahí afuera.",
        "Motores listos, capitán. Hace cuatro mil quinientos millones de años, la Tierra empezó igual que nosotros."
    )

    // ------------------------------------------------------------------
    // Regiones: lo que se dice al entrar y lo que se cuenta despues
    // ------------------------------------------------------------------

    val briefing = arrayOf(
        "Capitán, estamos en un cinturón de asteroides. Son restos de la formación de un sistema solar: " +
            "rocas que nunca llegaron a unirse en un planeta. Aquí empezamos todos.",
        "Capitán, entramos en una nebulosa. Es una nube gigante de gas y polvo, sobre todo hidrógeno. " +
            "El azul es luz de estrellas jóvenes rebotando en el polvo. Ojo con las corrientes: nos van a empujar.",
        "Atención, capitán: zona volcánica. Aquí las rocas están tan calientes que se funden. " +
            "Hay más energía, pero también más meteoritos. Manténgase alerta.",
        "Capitán, bienvenido al jardín cósmico. Estamos en la zona habitable: ni tan cerca de la estrella " +
            "para hervir, ni tan lejos para congelarnos. Aquí el agua puede ser líquida, y donde hay agua, puede haber vida.",
        "Capitán, salimos al vacío. Aquí casi no hay nada: ni gas, ni luz, ni estrellas cerca. " +
            "Pero en la oscuridad viven los agujeros negros. Vamos con cuidado."
    )

    private val datos = arrayOf(
        arrayOf(
            "En nuestro sistema solar, el cinturón de asteroides está entre Marte y Júpiter. La gravedad de Júpiter no dejó que esas rocas formaran un planeta.",
            "En las películas los asteroides van apretados, pero en realidad están separados por cientos de miles de kilómetros. Una nave podría cruzar el cinturón sin ver ninguno.",
            "Ceres es el objeto más grande del cinturón: casi mil kilómetros de ancho. Hoy lo llamamos planeta enano.",
            "Todo el cinturón de asteroides junto pesa menos que nuestra Luna, capitán.",
            "Algunos asteroides son de hierro y níquel casi puro. Son pedazos del núcleo de planetas bebé que se rompieron.",
            "Muchos meteoritos que caen a la Tierra vienen de un cinturón como este. Son piedras de hace cuatro mil quinientos millones de años.",
            "Así nacen los planetas: por acreción. Polvo que se pega a polvo, rocas que chocan y se quedan juntas. Justo lo que estamos haciendo."
        ),
        arrayOf(
            "Las nebulosas son guarderías de estrellas. Cuando el gas se amontona por su propia gravedad, se calienta y se enciende una estrella nueva.",
            "La nebulosa de Orión está a unos mil trescientos años luz de la Tierra. En una noche oscura se ve a simple vista, en la espada del cazador.",
            "Una nebulosa es más vacía que el mejor vacío de un laboratorio. Pero mide tantos años luz que junta la masa de miles de soles.",
            "Los Pilares de la Creación, en la nebulosa del Águila, son columnas de gas de varios años luz de alto. Dentro se están formando estrellas ahora mismo.",
            "Las corrientes que nos empujan son vientos de estrellas recién nacidas. Cuando vayan a favor, déjese llevar, capitán.",
            "La nebulosa del Cangrejo es lo que quedó de una estrella que explotó. Los astrónomos chinos la vieron brillar de día en el año mil cincuenta y cuatro.",
            "En las nebulosas frías se forma hielo sobre los granos de polvo. Así llega el agua a los planetas nuevos."
        ),
        arrayOf(
            "Ío, una luna de Júpiter, es el lugar con más volcanes del sistema solar. Júpiter la estira y la aprieta con su gravedad, y eso la calienta por dentro.",
            "Olympus Mons, en Marte, es el volcán más grande que conocemos: casi tres veces más alto que el Everest.",
            "Cuando la Tierra era joven, su superficie era un océano de lava. Tardó millones de años en enfriarse y formar corteza.",
            "En Venus hay más de mil volcanes y la superficie pasa de cuatrocientos cincuenta grados. Ahí el plomo se derrite.",
            "Los volcanes no solo destruyen, capitán: sus gases formaron la primera atmósfera de la Tierra.",
            "Esta región brilla en rojo porque aquí cerca hay una estrella moribunda que lo calienta todo."
        ),
        arrayOf(
            "A la zona habitable también la llaman zona Ricitos de Oro: ni muy caliente, ni muy fría. La Tierra está justo en medio de la nuestra.",
            "El sistema TRAPPIST uno tiene siete planetas del tamaño de la Tierra, y tres están en su zona habitable. Queda a unos cuarenta años luz.",
            "Ya conocemos más de cinco mil planetas fuera del sistema solar. Hace treinta y cinco años no conocíamos ni uno.",
            "El carbono, el oxígeno y el hierro de su cuerpo se fabricaron dentro de estrellas, capitán. Somos polvo de estrellas, literalmente.",
            "La primera vida de la Tierra fueron microbios, hace más de tres mil quinientos millones de años. Casi toda la historia de la vida fue invisible a simple vista.",
            "Europa, una luna de Júpiter, esconde bajo el hielo un océano con más agua que todos los océanos de la Tierra."
        ),
        arrayOf(
            "Entre las galaxias hay huecos enormes llamados vacíos cósmicos. El vacío de Boyero mide unos trescientos millones de años luz.",
            "Un agujero negro es materia tan apretada que ni la luz escapa. El borde sin retorno se llama horizonte de sucesos.",
            "Si cayéramos a un agujero negro, la gravedad nos estiraría como un fideo. Los científicos lo llaman, en serio, espaguetización.",
            "En el centro de nuestra galaxia hay un agujero negro llamado Sagitario A estrella. Pesa como cuatro millones de soles.",
            "Casi todo el universo está hecho de cosas que no vemos: materia oscura y energía oscura. Lo que brilla es apenas un cinco por ciento.",
            "El universo se expande, y cada vez más rápido. Las galaxias lejanas se alejan como puntos en un globo que se infla.",
            "La luz de las estrellas tarda en llegar. Mirar lejos es mirar al pasado, capitán."
        )
    )

    private val cursor = IntArray(datos.size)

    /** El siguiente dato de la region, sin repetir hasta agotarlos. */
    fun dato(region: Int, rnd: Random): String {
        val r = region.coerceIn(0, datos.size - 1)
        val list = datos[r]
        if (cursor[r] == 0) list.shuffle(rnd)
        val line = list[cursor[r] % list.size]
        cursor[r] = (cursor[r] + 1) % list.size
        return line
    }

    // ------------------------------------------------------------------
    // Evolucion del planeta
    // ------------------------------------------------------------------

    val evolucion = mapOf(
        Stage.PROTOPLANETA to "Capitán, ya somos un protoplaneta. Tenemos masa suficiente para que la gravedad nos redondee. Y el agua empieza a quedarse en la superficie.",
        Stage.PLANETA_VIVO to "Detecto vida en la superficie, capitán. Algas, musgo, algo que respira. En la Tierra este paso tardó casi mil millones de años.",
        Stage.EVOLUCIONADO to "Capitán, se encienden luces en el lado nocturno. Ciudades. Alguien ahí abajo está mirando al cielo y preguntándose qué hay afuera.",
        Stage.MUNDO_COSMICO to "Tenemos anillos y lunas, capitán, como Saturno. Los anillos son hielo y roca que la gravedad no deja juntar. Somos un mundo cósmico."
    )

    // ------------------------------------------------------------------
    // Lo que pasa durante el viaje
    // ------------------------------------------------------------------

    val turbulencia = arrayOf(
        "Capitán, turbulencia gravitacional. Hay menos recursos y más golpes. Agárrese.",
        "Entramos en turbulencia. Gas denso y rocas a la deriva: maniobre con cuidado.",
        "Atención, turbulencia. Muchos cuerpos tiran de nosotros a la vez. Los astrónomos llaman a esto un sistema caótico."
    )

    val calma = arrayOf(
        "Turbulencia superada, capitán. El espacio se calma: buen momento para recoger.",
        "Aguas tranquilas otra vez. Aprovechemos para crecer.",
        "Ya pasó. Bien pilotado, capitán."
    )

    val lluvia = arrayOf(
        "¡Capitán, lluvia de meteoritos! En una atmósfera serían estrellas fugaces. Aquí nos golpean. ¡Esquívelos!",
        "Lluvia de meteoritos entrante. En la Tierra la más famosa es la de las Perseidas, cada agosto. Esta viene directo hacia nosotros."
    )

    val tormenta = arrayOf(
        "Tormenta de energía, capitán. Es como el viento solar: partículas que salen disparadas de una estrella. En la Tierra pintan las auroras. ¡Recójala!",
        "Capitán, tormenta de energía. Llénese el tanque: el impulso y el escudo se alimentan de esto."
    )

    val cofre = arrayOf(
        "Capitán, detecto un contenedor a la deriva. Alguien lo perdió hace mucho. Vamos por él.",
        "Hay un cofre flotando cerca, capitán. Señal débil, pero real."
    )

    const val supernova = "¡Capitán, esa estrella va a estallar! Una supernova brilla más que una galaxia entera. ¡Salga del círculo ya!"

    val supervivencia = arrayOf(
        "Sobrevivimos a la supernova. Lo que lanzó son elementos pesados: el hierro de su sangre se forjó en una explosión así, capitán.",
        "La onda pasó de largo. Y mire todo lo que dejó: una supernova siembra el espacio de material para nuevos planetas."
    )

    val agujeroNegro = arrayOf(
        "Capitán, agujero negro a la vista. No se acerque: pasado el horizonte de sucesos, ni la luz sale.",
        "Hay un agujero negro cerca. Vea cómo arrastra todo a su alrededor. Mantengamos distancia."
    )

    val cometa = arrayOf(
        "Un cometa, capitán. Es una bola de hielo y polvo. Su cola siempre apunta lejos de la estrella, empujada por el viento solar.",
        "Cometa a la vista. El cometa Halley pasa cerca de la Tierra cada setenta y seis años. Vuelve en el dos mil sesenta y uno."
    )

    fun orbita(landmark: String): String = "Capitán, estamos entrando en la órbita de ${landmark.lowercase()}. Reduzca un poco, quiero verlo de cerca."

    private val hitos = mapOf(
        "Nucleo de la primera roca" to "El núcleo de la primera roca. Dicen que fue lo primero que se formó en este sector. Todo lo demás vino después.",
        "Estacion abandonada Kalix" to "La estación Kalix. Dejó de responder hace seiscientos años. Sus paneles siguen girando hacia una estrella que ya no está.",
        "La estrella moribunda" to "La estrella moribunda. Es una gigante roja: se quedó sin hidrógeno y se infló. Así terminará nuestro Sol, dentro de unos cinco mil millones de años.",
        "El arbol de mundos" to "El árbol de mundos. Planetas unidos por puentes de gas y polvo. Nadie sabe si lo formó la naturaleza... o alguien.",
        "Corazon del Devorador" to "El corazón del Devorador. Un agujero negro supermasivo. Estamos en el borde de lo que se puede explorar, capitán."
    )

    fun hito(landmark: String): String = hitos[landmark] ?: "$landmark. Algo antiguo duerme aquí."

    const val frontera = "No tenemos masa para cruzar, capitán. La frontera nos empuja de vuelta. Crezcamos un poco más."

    fun rivalDetectado(who: String) = "Capitán, otro planeta en el radar: $who. Compite por la misma masa que nosotros."

    fun rivalAbsorbido(who: String) = "$who ya es parte de nosotros, capitán."

    val mision = arrayOf("Misión cumplida, capitán.", "Objetivo completado. Buen trabajo.", "Una menos, capitán.")

    val hambre = arrayOf(
        "Capitán, el núcleo se enfría. Necesitamos absorber algo pronto.",
        "Estamos perdiendo masa. Busquemos comida, capitán.",
        "Sin comer, el planeta se enfría y encoge. Vamos hacia los recursos."
    )

    val golpe = arrayOf(
        "¡Impacto! Perdimos corteza, pero seguimos.",
        "Nos dieron, capitán. Nada que no se pueda reparar.",
        "Golpe recibido. Cuidado con lo que es más grande que nosotros."
    )

    val muerte = arrayOf(
        "Capitán... el planeta se deshace. Fue un honor volar con usted.",
        "Perdimos el planeta. Pero cada mundo que se rompe deja polvo para el siguiente.",
        "Se acabó, capitán. Guardé todo en el registro. Volvamos a intentarlo."
    )

    const val renacer = "Lo reconstruí, capitán. Segunda oportunidad. Que cuente."

    // ------------------------------------------------------------------
    // Consejos: lo util que se puede decir en cada momento
    // ------------------------------------------------------------------

    fun hitoCerca(name: String, dist: Int) =
        "Capitán, señal a $dist unidades: ${name.lowercase()}. Siga la flecha, vale la pena."

    fun fronteraFalta(region: String, falta: Int) =
        "Para entrar en ${region.lowercase()} nos faltan $falta de masa, capitán."

    fun fronteraLista(region: String) =
        "Ya tenemos masa para entrar en ${region.lowercase()}. La frontera está abierta, capitán."

    fun misionCerca(titulo: String, falta: Int) =
        "$titulo. Faltan $falta, capitán."

    fun rivalMayor(name: String) =
        "$name es más grande que nosotros. Evítelo hasta que crezcamos."

    fun rivalMenor(name: String) =
        "$name es más pequeño que nosotros, capitán. Podemos absorberlo."

    fun rumbo(tipo: String) =
        "Vamos camino de ser un mundo $tipo. Siga absorbiendo lo mismo, capitán."

    fun rumboCerca(recurso: String, tipo: String) =
        "Un poco más de $recurso y seremos un mundo $tipo."

    fun cristal(n: Int) =
        "Llevamos $n de cristal. Ese no se pierde aunque caigamos: guárdelo para mejoras."

    fun combo(n: Int) =
        "¡$n seguidas, capitán! Mientras no nos toquen, todo vale más."

    /** Lo que responde cuando el capitan le habla. */
    fun estado(regionName: String, stage: Stage, level: Int): String =
        "Estamos en ${regionName.lowercase()}, capitán. Somos ${stage.title.lowercase()}, nivel $level."
}
