package com.leafvibe.leafobservatoire
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{ObservatoireScreen()}}}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ObservatoireScreen(){
 val ctx=androidx.compose.ui.platform.LocalContext.current;val prefs=remember{ctx.getSharedPreferences("leafobservatoire",0)}
 var name by remember{mutableStateOf("")};var type by remember{mutableStateOf("Organisation")};var place by remember{mutableStateOf("")};var positive by remember{mutableStateOf("")};var negative by remember{mutableStateOf("")};var source by remember{mutableStateOf("")};var rating by remember{mutableIntStateOf(3)};var message by remember{mutableStateOf("")}
 fun load():List<String>{return try{val a=JSONArray(prefs.getString("items","[]"));(0 until a.length()).map{a.getString(it)}}catch(e:Exception){emptyList()}}
 var entries by remember{mutableStateOf(load())}
 MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF28734A),secondary=Color(0xFF9A704B))){Scaffold(topBar={CenterAlignedTopAppBar(title={Text("LeafObservatoire")})}){p->Column(Modifier.fillMaxSize().padding(p).padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
 Text("Observatoire des organisations et services",style=MaterialTheme.typography.titleLarge);Text("Consigne tes observations, points positifs et négatifs avec leurs sources. Les avis restent personnels et enregistrés sur l’appareil.")
 Row(horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("Organisation","Service","Lieu","Produit").forEach{FilterChip(selected=type==it,onClick={type=it},label={Text(it)})}}
 OutlinedTextField(name,{name=it},label={Text("Nom observé")},modifier=Modifier.fillMaxWidth());OutlinedTextField(place,{place=it},label={Text("Ville / contexte")},modifier=Modifier.fillMaxWidth())
 Text("Évaluation personnelle : $rating / 5");Slider(value=rating.toFloat(),onValueChange={rating=it.toInt().coerceIn(1,5)},valueRange=1f..5f,steps=3)
 OutlinedTextField(positive,{positive=it},label={Text("Points positifs")},modifier=Modifier.fillMaxWidth(),minLines=2);OutlinedTextField(negative,{negative=it},label={Text("Points à améliorer")},modifier=Modifier.fillMaxWidth(),minLines=2);OutlinedTextField(source,{source=it},label={Text("Source ou lien consulté")},modifier=Modifier.fillMaxWidth())
 Button(onClick={if(name.isBlank())message="Indique un nom avant d’enregistrer." else{val o=JSONObject().put("name",name).put("type",type).put("place",place).put("positive",positive).put("negative",negative).put("source",source).put("rating",rating);entries=(listOf(o.toString())+entries).take(100);prefs.edit().putString("items",JSONArray(entries).toString()).apply();name="";place="";positive="";negative="";source="";message="Fiche enregistrée."}},modifier=Modifier.fillMaxWidth()){Text("Enregistrer l’observation")};if(message.isNotEmpty())Text(message)
 Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text("Mes observations",style=MaterialTheme.typography.titleMedium);TextButton(onClick={entries=emptyList();prefs.edit().remove("items").apply()}){Text("Effacer")}}
 LazyColumn(verticalArrangement=Arrangement.spacedBy(7.dp)){items(entries){raw->val o=JSONObject(raw);ElevatedCard(Modifier.fillMaxWidth()){Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(o.optString("name"),style=MaterialTheme.typography.titleMedium);Text(o.optString("type")+" • "+o.optString("place"));Text("Note personnelle : "+o.optInt("rating")+"/5");if(o.optString("positive").isNotBlank())Text("Positif : "+o.optString("positive"));if(o.optString("negative").isNotBlank())Text("À améliorer : "+o.optString("negative"));if(o.optString("source").isNotBlank())Text("Source : "+o.optString("source"))}}}}
 }}}}