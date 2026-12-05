grammar Arduinoml;


/******************
 ** Parser rules **
 ******************/

root            :   declaration bricks states EOF;

declaration     :   'application' name=IDENTIFIER;

bricks          :   (sensor|actuator|screen|analogSensor|analogActuator)+;
    sensor      :   'sensor'   location ;
    actuator    :   'actuator' location ;
    screen      :   'screen' id=IDENTIFIER ':' bus=BUS_NAME;
    location    :   id=IDENTIFIER ':' port=PORT_NUMBER;
    analogSensor    :   'analog' 'sensor'   id=IDENTIFIER ':' port=ANALOG_PORT ;
    analogActuator  :   'analog' 'actuator' location ;

states          :   state+;
    state       :   initial? name=IDENTIFIER '{'  action+ transition+ '}';
    action      :   receiver=IDENTIFIER '<=' value=SIGNAL # signalAction
                |   receiver=IDENTIFIER '[' line=(PORT_NUMBER|NUMBER) ']' '<=' part ('+' part)* # displayAction
                |   receiver=IDENTIFIER '<=' constant=number    # constantAction
                |   receiver=IDENTIFIER '<=' source=IDENTIFIER  # sensorValueAction
                ;
    transition  :   condition '=>' next=IDENTIFIER ;
    part        :   text=TEXT | brick=IDENTIFIER;
    initial     :   '->';

    // Conditions : par ordre de priorité décroissante (parenthèses > not > and > or)
    condition   :   '(' condition ')'                           # parenCondition
                |   'not' condition                             # notCondition
                |   left=condition 'and' right=condition        # andCondition
                |   left=condition 'or'  right=condition        # orCondition
                |   trigger=IDENTIFIER 'is' value=SIGNAL        # signalCondition
                |   trigger=IDENTIFIER 'is' edge=EDGE           # edgeCondition    // front : le capteur VIENT de changer
                |   trigger=IDENTIFIER comparator threshold=number  # thresholdCondition
                ;

    comparator  :   '<' | '<=' | '>' | '>=' | '==' ;
    number      :   NUMBER | PORT_NUMBER ;

/*****************
 ** Lexer rules **
 *****************/

PORT_NUMBER     :   [1-9] | '10' |'11' | '12';
NUMBER          :   DIGIT+;
BUS_NAME        :   'BUS1' | 'BUS2' | 'BUS3';
TEXT            :   '"' ~["\\\r\n]* '"';
ANALOG_PORT     :   'A' [1-5];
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
