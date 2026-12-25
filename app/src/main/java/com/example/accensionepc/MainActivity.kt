
package com.example.accensionepc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

class MainActivity : ComponentActivity() {

    private val mac = "50:A1:32:52:DC:B3"
    private val broadcast = "255.255.255.255"
    private val wolPort = 9

    // Inseriremo l'indirizzo IP del Mini PC nel prossimo passaggio
    private val pcIp = "192.168.1.100"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AccensionePC()
        }
    }

    private suspend fun sendWOL(): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val macBytes = mac.split(":")
                    .map { it.toInt(16).toByte() }
                    .toByteArray()

                val packetData = ByteArray(102)

                for (i in 0 until 6) {
                    packetData[i] = 0xFF.toByte()
                }

                for (i in 0 until 16) {
                    System.arraycopy(
                        macBytes, 0,
                        packetData, 6 + i * 6, 6
                    )
                }

                DatagramSocket().use { socket ->
                    socket.broadcast = true

                    val packet = DatagramPacket(
                        packetData,
                        packetData.size,
                        InetAddress.getByName(broadcast),
                        wolPort
                    )

                    socket.send(packet)
                }

                true
            } catch (e: Exception) {
                false
            }
        }

    private suspend fun checkPC(): Boolean =
        withContext(Dispatchers.IO) {
            try {
                Socket().use { socket ->
                    socket.connect(
                        InetSocketAddress(pcIp, 135),
                        1500
                    )
                }
                true
            } catch (e: Exception) {
                false
            }
        }

    @Composable
    private fun AccensionePC() {

        var pcOnline by remember { mutableStateOf(false) }
        var sending by remember { mutableStateOf(false) }
        var message by remember { mutableStateOf("Controllo PC...") }

        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            while (true) {
                pcOnline = checkPC()
                message = if (pcOnline) {
                    "PC acceso"
                } else {
                    "PC spento o non raggiungibile"
                }
                kotlinx.coroutines.delay(5000)
            }
        }

        MaterialTheme(
            colorScheme = darkColorScheme(
                background = Color(0xFF101820),
                surface = Color(0xFF1C2732),
                primary = Color(0xFF20C878)
            )
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFF101820)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {

                    Text(
                        "ACCENSIONE PC",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )

                    Spacer(Modifier.height(45.dp))

                    Text(
                        message,
                        color = if (pcOnline)
                            Color(0xFF20C878)
                        else Color.LightGray
                    )

                    Spacer(Modifier.height(35.dp))

                    Button(
                        onClick = {
                            scope.launch {
                                sending = true
                                val ok = sendWOL()
                                message = if (ok) {
                                    "Segnale inviato al Mini PC"
                                } else {
                                    "Errore durante l'invio"
                                }
                                sending = false
                            }
                        },
                        enabled = !sending,
                        modifier = Modifier.size(190.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF20C878)
                        )
                    ) {
                        Text(
                            if (sending) "INVIO..." else "⏻",
                            color = Color.White,
                            style = MaterialTheme.typography.displayLarge
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    Text(
                        "ACCENDI PC",
                        color = Color.White
                    )

                    Spacer(Modifier.height(35.dp))

                    Text(
                        "Wake-on-LAN",
                        color = Color.Gray
                    )
                }
            }
        }
    }
}
