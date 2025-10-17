package com.example.sopadeletras

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableString
import android.text.style.StrikethroughSpan
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.gridlayout.widget.GridLayout
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private val size = 9
    val  verde = Color.parseColor("#00C853")
    private val palabras = listOf(
        "NANAMI","ITADORI","SUKUNA","GOJO","INUMAKI","MAKI","GETO","MEGUMI","NOBARA","MAGITO"
    )


    private lateinit var grid: GridLayout
    private lateinit var Errores: TextView
    private lateinit var Restantes: TextView
    private lateinit var Encontradas: TextView
    private lateinit var lista_palabras: ListView
    private lateinit var btn_Iniciar: Button

    private var errores = 0
    private var restantes = 0
    private var encontradas = 0

    private lateinit var tablero: Array<CharArray>


    private lateinit var celdas: Array<Array<TextView>>
    private val celdas_encontradas = mutableSetOf<Pair<Int,Int>>()
    private val palabras_encontradas = mutableSetOf<String>()

    private lateinit var posicionesPorPalabra: Map<String, List<Pair<Int,Int>>>
    private lateinit var palabrasPorCelda: Map<Pair<Int,Int>, List<String>>

    private lateinit var adapter: ArrayAdapter<CharSequence>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sys.left, sys.top, sys.right, sys.bottom)
            insets
        }

        grid = findViewById(R.id.gridBoard)
        Errores = findViewById(R.id.Errores)
        Restantes = findViewById(R.id.Restantes)
        Encontradas = findViewById(R.id.Encontradas)
        lista_palabras = findViewById(R.id.PalabrasLista)
        btn_Iniciar = findViewById(R.id.btn_iniciar_juego)


        adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            palabras.map { it as CharSequence }
        )
        lista_palabras.adapter = adapter

        btn_Iniciar.setOnClickListener {
            iniciarJuego() }
    }

    private fun iniciarJuego() {
        errores = 0
        encontradas = 0
        restantes = palabras.size
        palabras_encontradas.clear()
        celdas_encontradas.clear()

        actualizarIndicadores()

        grid.columnCount = size
        grid.rowCount = size


        val resultado = generarTablero(size, palabras)
        tablero = resultado.board
        posicionesPorPalabra = resultado.positions


        palabrasPorCelda = listacordenadas(posicionesPorPalabra)

        pintarTablero(tablero)


        adapter.clear()
        adapter.addAll(palabras)
        adapter.notifyDataSetChanged()
    }

    private fun listacordenadas(posPorPal: Map<String, List<Pair<Int,Int>>>): Map<Pair<Int,Int>, List<String>> {
        val m = mutableMapOf<Pair<Int,Int>, MutableList<String>>()
        for ((w, path) in posPorPal) {
            for (p in path) {
                m.getOrPut(p) { mutableListOf() }.add(w)
            }
        }
        return m.mapValues { it.value.toList() }
    }

    private fun actualizarIndicadores() {
        Errores.text = "Errores: $errores"
        Restantes.text = "Palabras restantes: $restantes"
        Encontradas.text = "Palabras encontradas: $encontradas"
        if (errores == 5) {
            AlertDialog.Builder(this)
                .setTitle("Avisor")
                .setMessage(" Errores 5 perdiste")
                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                .show()
            iniciarJuego()
        }
        if (encontradas == 10)
        {
            AlertDialog.Builder(this)
                .setTitle("Avisor")
                .setMessage(" Encontraste todas Ganaste")
                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                .show()
            iniciarJuego()
        }

    }

    private fun pintarTablero(tab: Array<CharArray>) {
        grid.removeAllViews()
        celdas = Array(size) { Array(size) { TextView(this) } }

        val cellDp = 36
        val cellheig = 51
        val marginDp = 2
        val heig = dp(cellheig)
        val cellPx = dp(cellDp)
        val marginPx = dp(marginDp)

        for (row in 0 until size) {
            for (col in 0 until size) {
                val tv = TextView(this).apply {
                    text = tab[row][col].toString()
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                    typeface = Typeface.DEFAULT_BOLD
                    gravity = Gravity.CENTER
                    setBackgroundColor(0xFFEFEFEF.toInt())
                }

                val lp = GridLayout.LayoutParams(
                    GridLayout.spec(row),
                    GridLayout.spec(col)
                ).apply {
                    width = cellPx
                    height = heig
                    setMargins(marginPx, marginPx, marginPx, marginPx)
                }

                tv.setOnClickListener { alTocarCelda(col, row) }
                grid.addView(tv, lp)
                celdas[row][col] = tv
            }
        }

        grid.requestLayout()
        grid.invalidate()
        Log.d("WordSearch","Children: ${grid.childCount}")
    }

    private fun alTocarCelda(x: Int, y: Int) {
        val palabrasEnCelda = palabrasPorCelda[x to y].orEmpty()
        if (palabrasEnCelda.isEmpty()) {
            errores++
            actualizarIndicadores()
            return
        }

        var marcoAlgunaNueva = false

        for (w in palabrasEnCelda) {
            if (!palabras_encontradas.contains(w)) {
                val path = posicionesPorPalabra[w].orEmpty()
                celdas_encontradas.addAll(path)
                color(path)
                palabras_encontradas.add(w)
                encontradas++
                restantes--
                tacharEnLista(w)
                marcoAlgunaNueva = true
            }
        }

        if (!marcoAlgunaNueva) {
            errores++
        }
        actualizarIndicadores()

    }

    private fun color(path: List<Pair<Int,Int>>) {
        for ((x,y) in path) {
            celdas[y][x].setBackgroundColor(verde)
        }
    }

    private fun dp(value: Int): Int {
        val metrics = resources.displayMetrics
        return (value * metrics.density).roundToInt()
    }

    private fun tacharEnLista(palabra: String) {
        val nuevos = palabras.map { w ->
            if (w == palabra) {
                SpannableString(w).apply {
                    setSpan(StrikethroughSpan(), 0, w.length, 0)
                }
            } else w
        }
        adapter.clear()
        adapter.addAll(nuevos)
        adapter.notifyDataSetChanged()
    }
}


private enum class Dir(val dx: Int, val dy: Int) {
    E(1,0), W(-1,0), N(0,-1), S(0,1), NE(1,-1), NW(-1,-1), SE(1,1), SW(-1,1)
}

data class BoardResult(
    val board: Array<CharArray>,
    val positions: Map<String, List<Pair<Int,Int>>>
)

fun generarTablero(
    tamaño: Int,
    palabras: List<String>,
    seed: Long = System.currentTimeMillis()
): BoardResult {
    val rng = Random(seed)
    val board = Array(tamaño) { CharArray(tamaño) { '\u0000' } }
    val dirs = Dir.values().toList()
    val posiciones = mutableMapOf<String, List<Pair<Int,Int>>>()

    fun canPlace(word: String, x: Int, y: Int, d: Dir): Boolean {
        var cx = x; var cy = y
        for (ch in word) {
            if (cx !in 0 until tamaño || cy !in 0 until tamaño) return false
            val c = board[cy][cx]
            if (c != '\u0000' && c != ch) return false
            cx += d.dx; cy += d.dy
        }
        return true
    }

    fun ruta(word: String, x: Int, y: Int, d: Dir): List<Pair<Int,Int>> {
        val list = ArrayList<Pair<Int,Int>>(word.length)
        var cx = x; var cy = y
        for (ch in word) {
            list.add(cx to cy)
            cx += d.dx; cy += d.dy
        }
        return list
    }

    fun place(word: String): Boolean {
        val maybeReversed = if (rng.nextBoolean()) word else word.reversed()
        repeat(tamaño * tamaño * dirs.size) {
            val d = dirs[rng.nextInt(dirs.size)]
            val x = rng.nextInt(tamaño)
            val y = rng.nextInt(tamaño)
            if (canPlace(maybeReversed, x, y, d)) {
                var cx = x; var cy = y
                for (ch in maybeReversed) {
                    board[cy][cx] = ch
                    cx += d.dx; cy += d.dy
                }
                posiciones[word] = ruta(maybeReversed, x, y, d)
                return true
            }
        }
        return false

    }

    val clean = palabras.map { it.trim().uppercase() }
    for (w in clean) { place(w) }


    for (r in 0 until tamaño) {
        for (c in 0 until tamaño) {
            if (board[r][c] == '\u0000') {
                board[r][c] = ('A'..'Z').random(rng)
            }
        }
    }

    return BoardResult(board, posiciones)
}
