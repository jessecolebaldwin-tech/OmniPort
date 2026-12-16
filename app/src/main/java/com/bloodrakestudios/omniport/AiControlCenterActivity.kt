package com.bloodrakestudios.omniport
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bloodrakestudios.omniport.rootmind.ai.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class AiControlCenterActivity : AppCompatActivity() {
 private val prefs by lazy { getSharedPreferences("rootmind_ai", MODE_PRIVATE) }
 private val secrets by lazy { AndroidKeystoreSecretProvider(this) }
 private val ink=0xFFF1F5F9.toInt(); private val muted=0xFF94A3B8.toInt()
 private val accent=0xFF63E6AD.toInt(); private val panel=0xFF111B24.toInt()
 private var localRuntime: LiteRtLocalModelRuntime?=null
 private val chatHistory=mutableListOf<AiMessage>()
 private lateinit var localStatus:TextView; private lateinit var status:TextView
 private lateinit var transcript:TextView; private lateinit var prompt:EditText
 private lateinit var routing:Spinner; private lateinit var endpoint:EditText
 private lateinit var model:EditText; private lateinit var apiKey:EditText
 private val modelPicker=registerForActivityResult(ActivityResultContracts.OpenDocument()){ uri:Uri? -> uri?.let{importLocalModel(it)} }

 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState); title="PROJECT CONTROL · AI CORE"
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(22,24,22,28);setBackgroundColor(0xFF090D13.toInt())}
  val scroll=ScrollView(this).apply{addView(root)}
  root.label("PROJECT CONTROL",25,accent,true);root.label("AI COMMAND CENTER",13,muted,true)
  root.label("Connect on-device intelligence and cloud providers.",14,ink)
  root.cardTitle("01  INTELLIGENCE ROUTING")
  root.label("Cloud use always requires approval for each request.",13,muted)
  val modes=listOf("Local only","Cloud only","Local first, cloud fallback","Ask before cloud")
  routing=Spinner(this).apply{adapter=ArrayAdapter(this@AiControlCenterActivity,android.R.layout.simple_spinner_dropdown_item,modes);setSelection(prefs.getInt("routing_mode",2).coerceIn(modes.indices))}
  root.addView(routing,matchWidth())
  root.cardTitle("02  LOCAL MODEL · LITERT-LM")
  localStatus=root.statusLine("LOCAL RUNTIME",currentModelStatus())
  root.label("Import a .litertlm model file. It is copied into private app storage and runs on-device. Model files can be hundreds of MB or several GB.",13,muted)
  root.actionButton("IMPORT LOCAL MODEL FILE"){modelPicker.launch(arrayOf("*/*"))}
  root.cardTitle("03  CLOUD PROVIDER · OPENAI-COMPATIBLE")
  endpoint=root.field("HTTPS base URL (example: https://api.openai.com/v1)",prefs.getString("endpoint","")?:"")
  model=root.field("Model identifier (provider-specific)",prefs.getString("model","")?:"")
  apiKey=root.field("API key (encrypted with Android Keystore)","")
  apiKey.inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
  root.label("Your API key is encrypted on this device using Android Keystore. Do not paste it into chat. Use a provider HTTPS API base URL and supported model name.",12,muted)
  root.actionButton("SAVE PROVIDER SETTINGS"){saveSettings()}
  root.cardTitle("04  LIVE AI CHAT")
  transcript=TextView(this).apply{text="ROOT//MIND ready. Load a local model or configure a cloud provider to begin.";textSize=14f;setTextColor(ink);setPadding(14,14,14,14);setBackgroundColor(panel)}
  root.addView(transcript,matchWidth());prompt=root.field("Message ROOT//MIND…","")
  root.actionButton("SEND MESSAGE"){sendMessage()}
  root.cardTitle("05  SAFETY")
  root.statusLine("CLOUD CONSENT","Fresh approval per request")
  root.statusLine("CREDENTIAL STORAGE","Android Keystore encryption")
  root.statusLine("PLUGIN EXECUTION","Not connected to chat yet")
  root.statusLine("EMERGENCY STOP","Not connected to execution yet")
  status=TextView(this).apply{text="Requests are sent only after you press Send. Cloud requests require a fresh approval.";setTextColor(muted);textSize=12f;setPadding(0,14,0,0)}
  root.addView(status);setContentView(scroll)
  val saved=File(filesDir,"rootmind-model.litertlm");if(saved.isFile)loadLocalModel(saved)
 }
 private fun currentModelStatus()=if(File(filesDir,"rootmind-model.litertlm").isFile)"MODEL IMPORTED · LOADING" else "NO MODEL IMPORTED"
 private fun importLocalModel(uri:Uri){
  status.text="Importing local model… Large files may take several minutes."
  lifecycleScope.launch{try{
   val file=withContext(Dispatchers.IO){
    val f=File(filesDir,"rootmind-model.litertlm")
    contentResolver.openInputStream(uri)?.use{input->FileOutputStream(f).use{output->input.copyTo(output)}}?:error("Could not open selected model.")
    require(f.length()>1024L*1024L){"Selected file is too small to be a language model."};f
   };loadLocalModel(file)
  }catch(e:Exception){status.text="Local model import error: ${e.message}"}}
 }
 private fun loadLocalModel(file:File){
  status.text="Loading local model. First startup can take a while…"
  lifecycleScope.launch{val runtime=LiteRtLocalModelRuntime(file,cacheDir);try{
   check(withContext(Dispatchers.IO){runtime.initialize()}){"Model file could not be initialized."}
   localRuntime?.close();localRuntime=runtime
   localStatus.text="READY · ${file.length()/(1024*1024)} MB · CPU";status.text="Local model loaded. Local inference is available without internet."
  }catch(e:Exception){runtime.close();localStatus.text="LOAD FAILED";status.text="Local model error: ${e.message}"}}
 }
 private fun saveSettings(){
  val url=endpoint.text.toString().trim()
  if(url.isNotEmpty()&&!url.startsWith("https://")){status.text="Cloud endpoint must begin with https://";return}
  if(apiKey.text?.isNotBlank()==true)try{secrets.saveCloudApiKey(apiKey.text.toString());apiKey.text?.clear()}catch(e:Exception){status.text="Secure key save failed: ${e.message}";return}
  prefs.edit().putString("endpoint",url).putString("model",model.text.toString().trim()).putInt("routing_mode",routing.selectedItemPosition).apply()
  status.text="Provider settings saved on this device."
 }
 private fun sendMessage(){
  val msg=prompt.text.toString().trim();if(msg.isEmpty())return
  val url=endpoint.text.toString().trim()
  if(url.isNotEmpty()&&!url.startsWith("https://")){status.text="Cloud endpoint must begin with https://";return}
  val mode=when(routing.selectedItemPosition){0->AiRoutingMode.LOCAL_ONLY;1->AiRoutingMode.CLOUD_ONLY;3->AiRoutingMode.ASK_BEFORE_CLOUD;else->AiRoutingMode.LOCAL_FIRST}
  val go:(Boolean)->Unit={approved->runRequest(msg,mode,approved)}
  if(mode==AiRoutingMode.LOCAL_ONLY)go(false) else AlertDialog.Builder(this).setTitle("Allow this cloud request?")
   .setMessage("If local inference cannot handle this request, ROOT//MIND may send this conversation to the configured cloud provider over HTTPS.")
   .setNegativeButton("Cancel"){_,_->status.text="Request cancelled. Nothing was sent."}
   .setPositiveButton("Approve this request"){_,_->go(true)}.show()
 }
 private fun runRequest(msg:String,mode:AiRoutingMode,consent:Boolean){
  prompt.text.clear();chatHistory.add(AiMessage("user",msg));appendTranscript("YOU",msg);status.text="Thinking…"
  prefs.edit().putString("endpoint",endpoint.text.toString().trim()).putString("model",model.text.toString().trim()).putInt("routing_mode",routing.selectedItemPosition).apply()
  lifecycleScope.launch{try{
   val local=localRuntime?.let{LocalAiProvider(it,"LiteRT-LM local model")}
   val cloud=CloudChatCompletionsProvider(CloudEndpointConfig(endpoint.text.toString().trim(),model.text.toString().trim(),true),secrets)
   val response=HybridAiRouter(local,cloud).generate(AiRequest(chatHistory.toList()),AiRoutingPolicy(mode,consent))
   chatHistory.add(AiMessage("assistant",response.text));appendTranscript("ROOT//MIND · ${response.provider}",response.text);status.text="Response received from ${response.model}."
  }catch(e:Exception){status.text="AI request failed: ${e.message}"}}
 }
 private fun appendTranscript(who:String,msg:String){transcript.append("\n\n$who\n$msg")}
 private fun LinearLayout.label(value:String,size:Int,color:Int,bold:Boolean=false){addView(TextView(this@AiControlCenterActivity).apply{text=value;textSize=size.toFloat();setTextColor(color);if(bold)setTypeface(typeface,android.graphics.Typeface.BOLD);setPadding(0,8,0,8)},matchWidth())}
 private fun LinearLayout.cardTitle(value:String){addView(TextView(this@AiControlCenterActivity).apply{text=value;textSize=15f;setTextColor(accent);setTypeface(typeface,android.graphics.Typeface.BOLD);setPadding(0,22,0,8)},matchWidth())}
 private fun LinearLayout.statusLine(name:String,value:String):TextView{val v=TextView(this@AiControlCenterActivity).apply{text="$name  ·  $value";textSize=12f;setTextColor(ink);setPadding(12,10,12,10);setBackgroundColor(panel)};addView(v,matchWidth());return v}
 private fun LinearLayout.field(hintText:String,value:String):EditText{val v=EditText(this@AiControlCenterActivity).apply{hint=hintText;setText(value);setTextColor(ink);setHintTextColor(muted);textSize=14f;setSingleLine(true)};addView(v,matchWidth());return v}
 private fun LinearLayout.actionButton(value:String,action:()->Unit){addView(Button(this@AiControlCenterActivity).apply{text=value;setOnClickListener{action()}},matchWidth())}
 private fun matchWidth()=LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT)
 override fun onDestroy(){localRuntime?.close();localRuntime=null;super.onDestroy()}
}
