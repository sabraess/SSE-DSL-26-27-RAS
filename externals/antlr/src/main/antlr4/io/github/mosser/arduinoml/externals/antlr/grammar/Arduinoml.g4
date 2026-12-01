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
                |   trigger=IDENTIFIER 'gets' edge=('pressed' | 'released')   # edgeCondition
                ;
    // "is HIGH/LOW"            -> SignalCondition : vraie TANT QUE le capteur a cette valeur
    // "gets pressed/released"  -> EdgeCondition   : vraie seulement AU MOMENT ou il change (front)

/*****************
 ** Lexer rules **
 *****************/

PORT_NUMBER     :   [1-9] | '11' | '12';
IDENTIFIER      :   LOWERCASE (LOWERCASE|UPPERCASE|DIGIT)+;
SIGNAL          :   'HIGH' | 'LOW';

/*************
 ** Helpers **
 *************/

fragment LOWERCASE  : [a-z];                                 // abstract rule, does not really exists
fragment UPPERCASE  : [A-Z];
fragment DIGIT      : [0-9];
NEWLINE             : ('\r'? '\n' | '\r')+      -> skip;
WS                  : ((' ' | '\t')+)           -> skip;     // who cares about whitespaces?
COMMENT             : '#' ~( '\r' | '\n' )*     -> skip;     // Single line comments, starting with a #
