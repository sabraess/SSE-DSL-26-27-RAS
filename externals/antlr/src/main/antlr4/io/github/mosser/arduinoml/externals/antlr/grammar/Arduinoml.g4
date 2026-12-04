grammar Arduinoml;


/******************
 ** Parser rules **
 ******************/

root            :   declaration bricks states EOF;

declaration     :   'application' name=IDENTIFIER;

bricks          :   (sensor|actuator)+;
    sensor      :   'sensor'   location ;
    actuator    :   'actuator' location ;
    location    :   id=IDENTIFIER ':' port=PORT_NUMBER;

states          :   state+;
    state       :   initial? name=IDENTIFIER '{'  action+ transition+ '}';
    action      :   receiver=IDENTIFIER '<=' value=SIGNAL;
    transition  :   condition '=>' next=IDENTIFIER ;
    initial     :   '->';

    // Conditions : par ordre de priorité décroissante (parenthèses > not > and > or)
    condition   :   '(' condition ')'                           # parenCondition
                |   'not' condition                             # notCondition
                |   left=condition 'and' right=condition        # andCondition
                |   left=condition 'or'  right=condition        # orCondition
                |   trigger=IDENTIFIER 'is' value=SIGNAL        # signalCondition
                |   trigger=IDENTIFIER 'is' edge=EDGE           # edgeCondition    // front : le capteur VIENT de changer
                ;

/*****************
 ** Lexer rules **
 *****************/

PORT_NUMBER     :   [1-9] | '11' | '12';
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
