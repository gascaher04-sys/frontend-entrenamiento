package com.example.biometricos.components

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.biometricos.dominios.Workout
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter

@Composable
fun VoiceRecordButton(
    isRecording: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier+
) {
    val color = if (isRecording) Color.Red else Color.Green
    val icon = if (isRecording) Icons.Default.Stop else Icons.Default.Mic
    
    Button(
        onClick = onClick,
        modifier = modifier
            .size(90.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = Color.Black
        )
    }
}

@Composable
fun WorkoutChart(workouts: List<Workout>, modifier: Modifier = Modifier) {
    val whiteColor = android.graphics.Color.WHITE
    val greenColor = android.graphics.Color.GREEN
    val blueColor = android.graphics.Color.CYAN // Color para el tiempo
    
    val recentWorkouts = workouts.takeLast(7)

    AndroidView(
        factory = { context ->
            BarChart(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                
                description.isEnabled = true
                description.text = "Km (Verde) vs Minutos (Cian)"
                description.textColor = whiteColor
                description.textSize = 9f
                
                legend.apply {
                    isEnabled = true
                    textColor = whiteColor
                    textSize = 10f
                    verticalAlignment = com.github.mikephil.charting.components.Legend.LegendVerticalAlignment.TOP
                    horizontalAlignment = com.github.mikephil.charting.components.Legend.LegendHorizontalAlignment.RIGHT
                    orientation = com.github.mikephil.charting.components.Legend.LegendOrientation.HORIZONTAL
                    setDrawInside(true)
                }

                setFitBars(true)
                
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    granularity = 1f
                    setDrawGridLines(false)
                    textColor = whiteColor
                    textSize = 10f
                    setCenterAxisLabels(true) // Cambiado para compatibilidad
                }
                
                axisLeft.apply {
                    textColor = greenColor
                    textSize = 10f
                    setDrawGridLines(true)
                    gridColor = android.graphics.Color.parseColor("#33FFFFFF")
                    axisMinimum = 0f
                }
                
                axisRight.apply {
                    isEnabled = true
                    textColor = blueColor
                    textSize = 10f
                    setDrawGridLines(false)
                    axisMinimum = 0f
                }
                
                animateY(1000)
                setTouchEnabled(true)
                setPinchZoom(false)
            }
        },
        update = { chart ->
            if (recentWorkouts.isEmpty()) {
                chart.clear()
                chart.setNoDataText("Sin datos de entrenamiento")
                chart.setNoDataTextColor(whiteColor)
                return@AndroidView
            }

            // Datos de Distancia (Eje Izquierdo)
            val distanceEntries = recentWorkouts.mapIndexed { index, workout ->
                BarEntry(index.toFloat(), workout.value)
            }
            
            // Datos de Tiempo (Eje Derecho)
            val timeEntries = recentWorkouts.mapIndexed { index, workout ->
                BarEntry(index.toFloat(), workout.durationMinutes.toFloat())
            }
            
            val distanceDataSet = BarDataSet(distanceEntries, "Distancia (Km)").apply {
                color = greenColor
                valueTextColor = whiteColor
                valueTextSize = 10f
                axisDependency = YAxis.AxisDependency.LEFT
                setDrawValues(true)
                valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = "${value}k"
                }
            }
            
            val timeDataSet = BarDataSet(timeEntries, "Tiempo (Min)").apply {
                color = blueColor
                valueTextColor = whiteColor
                valueTextSize = 10f
                axisDependency = YAxis.AxisDependency.RIGHT
                setDrawValues(true)
                valueFormatter = object : com.github.mikephil.charting.formatter.ValueFormatter() {
                    override fun getFormattedValue(value: Float): String = "${value.toInt()}m"
                }
            }
            
            val groupSpace = 0.3f
            val barSpace = 0.05f
            val barWidth = 0.3f 
            // (barWidth + barSpace) * 2 + groupSpace = (0.3 + 0.05) * 2 + 0.3 = 0.7 + 0.3 = 1.0 (Ancho de un intervalo)

            val data = BarData(distanceDataSet, timeDataSet).apply {
                this.barWidth = barWidth
            }
            
            chart.data = data
            chart.groupBars(0f, groupSpace, barSpace)
            
            chart.xAxis.apply {
                axisMinimum = 0f
                axisMaximum = recentWorkouts.size.toFloat()
                valueFormatter = IndexAxisValueFormatter(recentWorkouts.map { it.date })
            }
            
            chart.invalidate()
        },
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp)
    )
}

@Composable
fun WorkoutHistoryList(workouts: List<Workout>, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "BITÁCORA DE ACTIVIDAD",
            style = MaterialTheme.typography.labelLarge,
            color = Color.Green,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(workouts.reversed()) { workout ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${workout.value} ${workout.unit}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${workout.date} • ${workout.durationMinutes} min",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }
                        
                        Icon(
                            imageVector = if (workout.isSynced) Icons.Default.CloudDone else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = if (workout.isSynced) Color.Green else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutConfirmationDialog(
    value: Float,
    unit: String,
    minutes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E1E1E),
        title = { Text("Confirmar Registro", color = Color.Green) },
        text = {
            Column {
                Text("Distancia: $value $unit", color = Color.White, fontSize = 18.sp)
                Text("Tiempo: $minutes minutos", color = Color.White, fontSize = 18.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Green)
            ) { Text("Guardar", color = Color.Black) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = Color.Gray) }
        }
    )
}