// Extension 1 : LCD screen
// Au demarrage : affiche message constant
// Dès le premier appui il affiche l'état du capteur button et de l'actionneur LED 
// L'écran sur BUS2 occupe D10-D13 et A0-A3 : le bouton et la LED sont donc sur D9 et D8.

sensor "button" pin 9
actuator "led" pin 8
screen "lcd" onBus 2

state "startState" means led becomes low and lcd displays "Hi !! :(°)" onLine 0
state "on" means led becomes high and lcd displays "button := ", button onLine 0 and lcd displays "led := ", led onLine 1
state "off" means led becomes low and lcd displays "button := ", button onLine 0 and lcd displays "led := ", led onLine 1

initial startState

from startState to on when button becomes high
from on to off when button becomes low
from off to on when button becomes high

export "LcdStatus"