grammar Arduinoml;


/******************
 ** Parser rules **
 ******************/

root            :   declaration bricks states EOF;

declaration     :   'application' name=IDENTIFIER;

bricks          :   (sensor|actuator|analogSensor|analogActuator)+;
    sensor      :   'sensor'   location ;
    actuator    :   'actuator' location ;
    location    :   id=IDENTIFIER ':' port=PORT_NUMBER;
    // Extension 2 : capteur sur une entree analogique (A0..A5), actionneur sur une broche PWM
    analogSensor    :   'analog' 'sensor'   id=IDENTIFIER ':' port=ANALOG_PORT ;
    analogActuator  :   'analog' 'actuator' location ;

states          :   state+;
    state       :   initial? name=IDENTIFIER '{'  action+ transition+ '}';
    action      :   receiver=IDENTIFIER '<=' value=SIGNAL       # signalAction
                |   receiver=IDENTIFIER '<=' constant=number    # constantAction   // extension 2 : led <= 128
                |   receiver=IDENTIFIER '<=' source=IDENTIFIER  # sensorValueAction // extension 2 : led <= temp
                ;
    transition  :   condition '=>' next=IDENTIFIER ;
    initial     :   '->';

    // Conditions : par ordre de priorité décroissante (parenthèses > not > and > or)
    condition   :   '(' condition ')'                           # parenCondition
                |   'not' condition                             # notCondition
                |   left=condition 'and' right=condition        # andCondition
                |   left=condition 'or'  right=condition        # orCondition
                |   trigger=IDENTIFIER 'is' value=SIGNAL        # signalCondition
                |   trigger=IDENTIFIER 'is' edge=EDGE           # edgeCondition    // front : le capteur VIENT de changer
                |   trigger=IDENTIFIER comparator threshold=number  # thresholdCondition // extension 2 : temp > 600
                ;

    comparator  :   '<' | '<=' | '>' | '>=' | '==' ;
    // un nombre : "5" est lu comme PORT_NUMBER, "600" comme INT (le lexer prend le plus long)
    number      :   INT | PORT_NUMBER ;

/*****************
 ** Lexer rules **
 *****************/

PORT_NUMBER     :   [1-9] | '10' | '11' | '12';
ANALOG_PORT     :   'A' [0-5];
INT             :   [0-9]+;
IDENTIFIER      :   LOWERCASE (LOWERCASE|UPPERCASE|DIGIT)+;
SIGNAL          :   'HIGH' | 'LOW';
EDGE            :   'RISING' | 'FALLING';

/*************
 ** Helpers **
 *************/

fragment LOWERCASE  : [a-z];                                 // abstract rule, does not really exists
fragment UPPERCASE  : [A-Z];
fragment DIGIT      : [0-9];
NEWLINE             : ('\r'? '\n' | '\r')+      -> skip;
WS                  : ((' ' | '\t')+)           -> skip;     // who cares about whitespaces?
COMMENT             : '#' ~( '\r' | '\n' )*     -> skip;     // Single line comments, starting with a #
