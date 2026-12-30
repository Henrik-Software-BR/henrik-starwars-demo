// Demo de portfólio não comercial da Henrik Software (https://henrik.software), sob supervisão do desenvolvedor Ivam Marques
// (ivam.marques@henrik.software), para demonstrar um frontend Android integrado à SWAPI (https://swapi.dev).
// A SWAPI responde pelo serviço e pelos dados que disponibiliza; os direitos de Star Wars pertencem aos respectivos titulares.
package software.henrik.starwarsdemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import software.henrik.starwarsdemo.presentation.navigation.MainNavigation
import software.henrik.starwarsdemo.ui.theme.HenrikTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HenrikTheme {
                MainNavigation()
            }
        }
    }
}
