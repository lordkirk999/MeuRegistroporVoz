```kotlin
package br.com.meuregistro

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var coluna: LinearLayout
    private lateinit var campoData: EditText
    private lateinit var campoHora: EditText
    private lateinit var campoTipo: EditText
    private lateinit var campoFornecedor: EditText
    private lateinit var campoDescricao: EditText
    private lateinit var campoValor: EditText
    private lateinit var lista: LinearLayout

    private val registros = mutableListOf<Registro>()
    private var proximoId = 1
    private var indiceEditando = -1
    private val pedidoVoz = 10

    data class Registro(
        val id: Int,
        val data: String,
        val hora: String,
        val tipo: String,
        val fornecedor: String,
        val descricao: String,
        val valor: String,
        val status: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        carregarRegistros()

        coluna = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val tela = ScrollView(this).apply {
            addView(coluna)
        }

        coluna.addView(TextView(this).apply {
            text = "Meu Registro"
            textSize = 24f
        })

        campoData = adicionarCampo("Data")
        campoHora = adicionarCampo("Hora")
        campoTipo = adicionarCampo("Tipo")
        campoFornecedor = adicionarCampo("Fornecedor")
        campoDescricao = adicionarCampo("Descrição")
        campoValor = adicionarCampo("Valor")
        atualizarDataHora()

        coluna.addView(Button(this).apply {
            text = "🎙 Falar descrição"
            setOnClickListener { iniciarVoz() }
        })

        val botoes = LinearLayout(this)
        botoes.addView(Button(this).apply {
            text = "Salvar"
            setOnClickListener { salvar() }
        })
        botoes.addView(Button(this).apply {
            text = "Limpar tudo"
            setOnClickListener { confirmarLimpeza() }
        })
        coluna.addView(botoes)

        coluna.addView(TextView(this).apply {
            text = "Registros"
            textSize = 20f
            setPadding(0, 20, 0, 8)
        })

        lista = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        coluna.addView(
            lista,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        mostrarRegistros()
        setContentView(tela)
    }

    private fun adicionarCampo(rotulo: String): EditText {
        val campo = EditText(this).apply {
            hint = rotulo
            textSize = 16f
            singleLine = true
        }
        coluna.addView(campo)
        return campo
    }

    private fun atualizarDataHora() {
        val agora = Date()
        campoData.setText(
            SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(agora)
        )
        campoHora.setText(
            SimpleDateFormat("HH:mm", Locale("pt", "BR")).format(agora)
        )
    }

    private fun iniciarVoz() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Diga a descrição")
        }

        try {
            startActivityForResult(intent, pedidoVoz)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Reconhecimento de voz indisponível",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Deprecated("Recebe o resultado do reconhecimento de voz")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        dados: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, dados)

        if (requestCode == pedidoVoz && resultCode == RESULT_OK) {
            val texto = dados
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
            campoDescricao.setText(texto)
        }
    }

    private fun salvar() {
        val registro = Registro(
            id = if (indiceEditando >= 0) {
                registros[indiceEditando].id
            } else {
                proximoId++
            },
            data = campoData.text.toString(),
            hora = campoHora.text.toString(),
            tipo = campoTipo.text.toString(),
            fornecedor = campoFornecedor.text.toString(),
            descricao = campoDescricao.text.toString(),
            valor = campoValor.text.toString(),
            status = if (indiceEditando >= 0) {
                registros[indiceEditando].status
            } else {
                "PEND"
            }
        )

        if (indiceEditando >= 0) {
            registros[indiceEditando] = registro
            indiceEditando = -1
        } else {
            registros.add(registro)
        }

        guardarRegistros()
        mostrarRegistros()
        limparCampos()
        atualizarDataHora()
    }

    private fun limparCampos() {
        campoTipo.text.clear()
        campoFornecedor.text.clear()
        campoDescricao.text.clear()
        campoValor.text.clear()
    }

    private fun mostrarRegistros() {
        lista.removeAllViews()

        registros.forEachIndexed { indice, registro ->
            lista.addView(TextView(this).apply {
                text = "ID ${registro.id} • ${registro.data} ${registro.hora}\n" +
                    "${registro.tipo} • ${registro.fornecedor}\n" +
                    "${registro.descricao} • R$ ${registro.valor} • ${registro.status}"
                textSize = 15f
                setPadding(8, 12, 8, 4)
            })

            val botoes = LinearLayout(this).apply {
                gravity = Gravity.END
            }

            botoes.addView(Button(this).apply {
                text = "Editar"
                setOnClickListener { editar(indice) }
            })

            botoes.addView(Button(this).apply {
                text = "Excluir"
                setOnClickListener { confirmarExclusao(indice) }
            })

            lista.addView(botoes)
        }
    }

    private fun editar(indice: Int) {
        val registro = registros[indice]
        indiceEditando = indice
        campoData.setText(registro.data)
        campoHora.setText(registro.hora)
        campoTipo.setText(registro.tipo)
        campoFornecedor.setText(registro.fornecedor)
        campoDescricao.setText(registro.descricao)
        campoValor.setText(registro.valor)
        Toast.makeText(
            this,
            "Edite os campos e toque em Salvar",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun confirmarExclusao(indice: Int) {
        AlertDialog.Builder(this)
            .setMessage("Excluir este registro?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ ->
                registros.removeAt(indice)
                guardarRegistros()
                mostrarRegistros()
            }
            .show()
    }

    private fun confirmarLimpeza() {
        val entrada = EditText(this).apply {
            hint = "Digite APAGAR"
        }

        AlertDialog.Builder(this)
            .setTitle("Limpar todos os registros?")
            .setMessage("Para confirmar, digite APAGAR.")
            .setView(entrada)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar") { _, _ ->
                if (entrada.text.toString() == "APAGAR") {
                    registros.clear()
                    proximoId = 1
                    guardarRegistros()
                    mostrarRegistros()
                } else {
                    Toast.makeText(
                        this,
                        "Confirmação incorreta",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .show()
    }

    private fun guardarRegistros() {
        val array = JSONArray()
        registros.forEach { registro ->
            array.put(JSONObject().apply {
                put("id", registro.id)
                put("data", registro.data)
                put("hora", registro.hora)
                put("tipo", registro.tipo)
                put("fornecedor", registro.fornecedor)
                put("descricao", registro.descricao)
                put("valor", registro.valor)
                put("status", registro.status)
            })
        }

        getSharedPreferences("meu_registro", MODE_PRIVATE)
            .edit()
            .putString("registros", array.toString())
            .putInt("proximoId", proximoId)
            .apply()
    }

    private fun carregarRegistros() {
        val preferencias = getSharedPreferences("meu_registro", MODE_PRIVATE)
        proximoId = preferencias.getInt("proximoId", 1)

        val texto = preferencias.getString("
```
