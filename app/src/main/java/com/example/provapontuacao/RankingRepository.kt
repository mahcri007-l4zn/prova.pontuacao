package  com.example.provapontuacao

import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.toObjects

data class Pontuacao(
    @DocumentId val id: String = "",
    val nome: String = "",
    val pontos: Long = 0
)

class RankingRepository {

    private val db = Firebase.firestore
    private val colecao = db.collection("ranking")

    fun salvar(nome: String, pontos: Long = 0) =
        colecao.add(mapOf("nome" to nome, "pontos" to pontos))

    fun aumentar(id: String, quantidade: Long) =
        colecao.document(id).update("pontos", FieldValue.increment(quantidade))

    fun diminuir(id: String, quantidade: Long) {
        val ref = colecao.document(id)
        db.runTransaction { t ->
            val atual = t.get(ref).getLong("pontos") ?: 0L
            t.update(ref, "pontos", maxOf(0L, atual - quantidade))
        }
    }

    fun corrigir(id: String, novoValor: Long) =
        colecao.document(id).update("pontos", novoValor)

    fun apagar(id: String) = colecao.document(id).delete()

    fun ouvirRanking(onChange: (List<Pontuacao>) -> Unit): ListenerRegistration =
        colecao.orderBy("pontos", Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { snapshot, erro ->
                if (erro != null || snapshot == null) return@addSnapshotListener
                onChange(snapshot.toObjects<Pontuacao>())
            }
}