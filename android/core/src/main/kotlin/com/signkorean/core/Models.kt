package com.signkorean.core

import kotlinx.serialization.Serializable
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Serializable data class Progress(val status:String="new",val known:Int=0,val practice:Int=0,val streak:Int=0,val date:String?=null,val last:Long=0)
@Serializable data class SessionOptions(val level:String="easy",val count:Int=10,val categories:List<String> = CATEGORIES)
@Serializable data class Settings(val onboard:Boolean=false,val interests:List<String> = CATEGORIES,val roman:Boolean=false,val recent:SessionOptions=SessionOptions())
@Serializable data class LearningAction(val id:String,val j:String,val before:Progress?=null)
@Serializable data class LearningSession(val ids:List<String>,val index:Int=0,val name:String="Mixed signs",val source:String="home",val actions:List<LearningAction> = emptyList(),val undo:Boolean=false,val options:SessionOptions=SessionOptions()) {
    fun upcoming()=ids.drop(index+1).take(2)
    val complete get()=index==ids.size
}
@Serializable data class QuizSession(val questionIds:List<String>,val choiceOrders:Map<String,List<String>> = emptyMap(),val index:Int=0,val answers:Map<String,String> = emptyMap(),val contentVersion:String="1.0.0") { val complete get()=index==questionIds.size }
@Serializable data class AppState(val revision:Long=0,val settings:Settings=Settings(),val progress:Map<String,Progress> = emptyMap(),val learning:LearningSession?=null,val quiz:QuizSession?=null,val receipts:List<String> = emptyList(),val importDigests:List<String> = emptyList(),val recovery:String?=null,val pendingLocale:String?=null,val legacyEntitlement:String?=null)
enum class Judgment { KNOWN, PRACTICE }
val CATEGORIES=listOf("transport","food","shopping","stays","safety","public")

data class Card(val id:String,val category:String,val korean:String,val roman:String,val level:String,val photo:String,val location:String,val box:List<Float>,val width:Int,val height:Int)
data class Choice(val id:String,val text:String)
data class Question(val id:String,val cardId:String,val prompt:String,val choices:List<Choice>,val correct:String,val explanation:String,val region:List<Float>)
data class CardText(val gloss:String,val tip:String)
interface ContentCatalog {
    val cards:List<Card>
    val questions:List<Question>
    fun cardText(id:String,locale:String):CardText
    fun question(id:String,locale:String):Question
    fun audio(korean:String):String?
    fun text(key:String,locale:String):String
}
interface StateRepository {
    val states:Flow<AppState>
    suspend fun read():AppState
    /** Must commit all state changes atomically. Repeated operation IDs do not invoke transform. */
    suspend fun update(expectedRevision:Long?=null,operationId:String?=null,transform:(AppState)->AppState):AppState
}
interface DateProvider { fun today():LocalDate; fun now():Long }
interface RandomSource { fun nextInt(bound:Int):Int }
interface PronunciationPlayer { fun play(asset:String,onFinished:()->Unit,onError:()->Unit); fun stop(); fun close() }
interface LocaleController { fun current():String; fun set(locale:String) }
class RevisionConflict:IllegalStateException("Record changed. Reload and try again.")
