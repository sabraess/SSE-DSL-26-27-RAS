package io.github.mosser.arduinoml.externals.antlr;

import io.github.mosser.arduinoml.externals.antlr.grammar.*;


import io.github.mosser.arduinoml.kernel.App;
import io.github.mosser.arduinoml.kernel.behavioral.Action;
import io.github.mosser.arduinoml.kernel.behavioral.AnalogAction;
import io.github.mosser.arduinoml.kernel.behavioral.AnalogValue;
import io.github.mosser.arduinoml.kernel.behavioral.Comparator;
import io.github.mosser.arduinoml.kernel.behavioral.ConstantValue;
import io.github.mosser.arduinoml.kernel.behavioral.SensorValue;
import io.github.mosser.arduinoml.kernel.behavioral.ThresholdCondition;
import io.github.mosser.arduinoml.kernel.behavioral.BinaryCondition;
import io.github.mosser.arduinoml.kernel.behavioral.Condition;
import io.github.mosser.arduinoml.kernel.behavioral.EDGE;
import io.github.mosser.arduinoml.kernel.behavioral.EdgeCondition;
import io.github.mosser.arduinoml.kernel.behavioral.LogicalOperator;
import io.github.mosser.arduinoml.kernel.behavioral.NotCondition;
import io.github.mosser.arduinoml.kernel.behavioral.SignalAction;
import io.github.mosser.arduinoml.kernel.behavioral.SignalCondition;
import io.github.mosser.arduinoml.kernel.behavioral.State;
import io.github.mosser.arduinoml.kernel.behavioral.Transition;
import io.github.mosser.arduinoml.kernel.structural.AnalogActuator;
import io.github.mosser.arduinoml.kernel.structural.AnalogSensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalActuator;
import io.github.mosser.arduinoml.kernel.structural.SIGNAL;
import io.github.mosser.arduinoml.kernel.structural.Sensor;
import io.github.mosser.arduinoml.kernel.structural.DigitalSensor;
import io.github.mosser.arduinoml.kernel.behavioral.BrickStatusPart;
import io.github.mosser.arduinoml.kernel.behavioral.DisplayAction;
import io.github.mosser.arduinoml.kernel.behavioral.TextPart;
import io.github.mosser.arduinoml.kernel.structural.BUS;
import io.github.mosser.arduinoml.kernel.structural.DisplayableBrick;
import io.github.mosser.arduinoml.kernel.structural.LcdScreen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModelBuilder extends ArduinomlBaseListener {

    /********************
     ** Business Logic **
     ********************/

    private App theApp = null;
    private boolean built = false;

    public App retrieve() {
        if (built) { return theApp; }
        throw new RuntimeException("Cannot retrieve a model that was not created!");
    }

    /*******************
     ** Symbol tables **
     *******************/

    private Map<String, Sensor>   sensors   = new HashMap<>();
    private Map<String, DigitalActuator> actuators = new HashMap<>();
    private Map<String, AnalogActuator> analogActuators = new HashMap<>();
    private Map<String, State>    states  = new HashMap<>();
    private List<Binding>         bindings  = new ArrayList<>();
    private Map<String, LcdScreen> screens = new HashMap<>();


    private class Binding { // used to support state resolution for transitions
        State from;          // state that owns the transition
        String to;           // name of the next state, as its instance might not have been compiled yet
        Condition condition; // already built: sensors are declared before states
    }

    private State currentState = null;

    /** Nom utilisé mais jamais déclaré : erreur claire au lieu d'une NullPointerException dans ToWiring. */
    private static <T> T lookup(Map<String, T> table, String name, String kind) {
        T found = table.get(name);
        if (found == null) {
            throw new IllegalArgumentException(kind + " '" + name + "' utilise mais non declare");
        }
        return found;
    }

    /**************************
     ** Listening mechanisms **
     **************************/

    @Override
    public void enterRoot(ArduinomlParser.RootContext ctx) {
        built = false;
        theApp = new App();
    }

    @Override public void exitRoot(ArduinomlParser.RootContext ctx) {
        // Resolving states in transitions (now that every state exists)
        for (Binding binding : bindings) {
            Transition t = new Transition();
            t.setCondition(binding.condition);
            t.setNext(lookup(states, binding.to, "Etat"));
            binding.from.getTransitions().add(t);   // a state can own several transitions
        }
        this.built = true;
    }

    @Override
    public void enterDeclaration(ArduinomlParser.DeclarationContext ctx) {
        theApp.setName(ctx.name.getText());
    }

    @Override
    public void enterSensor(ArduinomlParser.SensorContext ctx) {
        Sensor sensor = new DigitalSensor();
        sensor.setName(ctx.location().id.getText());
        sensor.setPin(Integer.parseInt(ctx.location().port.getText()));
        this.theApp.getBricks().add(sensor);
        sensors.put(sensor.getName(), sensor);
    }

    @Override
    public void enterActuator(ArduinomlParser.ActuatorContext ctx) {
        DigitalActuator actuator = new DigitalActuator();
        actuator.setName(ctx.location().id.getText());
        actuator.setPin(Integer.parseInt(ctx.location().port.getText()));
        this.theApp.getBricks().add(actuator);
        actuators.put(actuator.getName(), actuator);
    }

    // A1..A5 -> broches 15..19
    @Override
    public void enterAnalogSensor(ArduinomlParser.AnalogSensorContext ctx) {
        AnalogSensor sensor = new AnalogSensor();
        sensor.setName(ctx.id.getText());
        sensor.setPin(14 + Integer.parseInt(ctx.port.getText().substring(1)));
        this.theApp.getBricks().add(sensor);
        sensors.put(sensor.getName(), sensor);
    }

    @Override
    public void enterAnalogActuator(ArduinomlParser.AnalogActuatorContext ctx) {
        AnalogActuator actuator = new AnalogActuator();
        actuator.setName(ctx.location().id.getText());
        actuator.setPin(Integer.parseInt(ctx.location().port.getText()));
        this.theApp.getBricks().add(actuator);
        analogActuators.put(actuator.getName(), actuator);
    }

    @Override
    public void enterState(ArduinomlParser.StateContext ctx) {
        State local = new State();
        local.setName(ctx.name.getText());
        this.currentState = local;
        this.states.put(local.getName(), local);
    }

    @Override
    public void exitState(ArduinomlParser.StateContext ctx) {
        this.theApp.getStates().add(this.currentState);
        this.currentState = null;
    }

    @Override
    public void enterSignalAction(ArduinomlParser.SignalActionContext ctx) {
        String name = ctx.receiver.getText();
        if (analogActuators.containsKey(name))
            throw new IllegalArgumentException("Actionneur '" + name + "' analogique : il attend une valeur 0..255 ou un capteur analogique, pas " + ctx.value.getText());
        SignalAction action = new SignalAction();
        action.setActuator(lookup(actuators, name, "Actionneur"));
        action.setValue(SIGNAL.valueOf(ctx.value.getText()));
        currentState.getActions().add(action);
    }

    @Override
    public void enterConstantAction(ArduinomlParser.ConstantActionContext ctx) {
        ConstantValue value = new ConstantValue();
        value.setValue(Integer.parseInt(ctx.constant.getText()));
        addAnalogAction(ctx.receiver.getText(), value);
    }

    @Override
    public void enterSensorValueAction(ArduinomlParser.SensorValueActionContext ctx) {
        String source = ctx.source.getText();
        Sensor sensor = lookup(sensors, source, "Capteur");
        if (!(sensor instanceof AnalogSensor))
            throw new IllegalArgumentException("Capteur '" + source + "' numerique : seule la valeur d'un capteur analogique peut etre recopiee");
        SensorValue value = new SensorValue();
        value.setSensor((AnalogSensor) sensor);
        addAnalogAction(ctx.receiver.getText(), value);
    }

    private void addAnalogAction(String name, AnalogValue value) {
        if (actuators.containsKey(name))
            throw new IllegalArgumentException("Actionneur '" + name + "' numerique : il attend HIGH ou LOW");
        AnalogAction action = new AnalogAction();
        action.setActuator(lookup(analogActuators, name, "Actionneur"));
        action.setValue(value);
        currentState.getActions().add(action);
    }

    @Override
    public void enterTransition(ArduinomlParser.TransitionContext ctx) {
        // Creating a placeholder as the next state might not have been compiled yet.
        Binding toBeResolvedLater = new Binding();
        toBeResolvedLater.from      = currentState;
        toBeResolvedLater.to        = ctx.next.getText();
        toBeResolvedLater.condition = buildCondition(ctx.condition());
        bindings.add(toBeResolvedLater);
    }

    @Override
    public void enterScreen(ArduinomlParser.ScreenContext ctx) {
        LcdScreen screen = new LcdScreen();
        screen.setName(ctx.id.getText());
        screen.setBus(BUS.valueOf(ctx.bus.getText()));
        this.theApp.getBricks().add(screen);
        screens.put(screen.getName(), screen);
    }

    @Override
    public void enterDisplayAction(ArduinomlParser.DisplayActionContext ctx) {
        DisplayAction action = new DisplayAction();
        action.setScreen(lookup(screens, ctx.receiver.getText(), "Ecran"));
        action.setLine(Integer.parseInt(ctx.line.getText()));
        for (ArduinomlParser.PartContext part : ctx.part()) {
            if (part.text != null) {
                String quoted = part.text.getText();
                TextPart text = new TextPart();
                text.setText(quoted.substring(1, quoted.length() - 1));   // sans les guillemets
                action.getParts().add(text);
            } else {
                BrickStatusPart status = new BrickStatusPart();
                status.setBrick(displayable(part.brick.getText()));
                action.getParts().add(status);
            }
        }
        currentState.getActions().add(action);
    }

    /**
     * Une brique affichable est un capteur ou un actionneur (numérique ou analogique), pas l'écran lui-même.
     */
    private DisplayableBrick displayable(String name) {
        if (sensors.containsKey(name)) {
            return sensors.get(name);
        }
        if (actuators.containsKey(name)) {
            return actuators.get(name);
        }
        if (analogActuators.containsKey(name)) {
            return analogActuators.get(name);
        }
        if (screens.containsKey(name)) {
            throw new IllegalArgumentException("L'ecran '" + name + "' ne peut pas s'afficher lui-meme");
        }
        throw new IllegalArgumentException("Capteur ou actionneur '" + name + "' utilise mais non declare");
    }
    
    /**
     * Transforms the parse tree of a condition into kernel Condition objects (recursive).
     *   b1 is HIGH and b2 is HIGH  ->  BinaryCondition(AND, SignalCondition(b1, HIGH), SignalCondition(b2, HIGH))
     */
    private Condition buildCondition(ArduinomlParser.ConditionContext ctx) {
        if (ctx instanceof ArduinomlParser.SignalConditionContext) {
            ArduinomlParser.SignalConditionContext c = (ArduinomlParser.SignalConditionContext) ctx;
            SignalCondition condition = new SignalCondition();
            condition.setSensor(lookup(sensors, c.trigger.getText(), "Capteur"));
            condition.setValue(SIGNAL.valueOf(c.value.getText()));
            return condition;
        }
        if (ctx instanceof ArduinomlParser.EdgeConditionContext) {
            // button is RISING  ->  EdgeCondition(button, RISING)
            ArduinomlParser.EdgeConditionContext c = (ArduinomlParser.EdgeConditionContext) ctx;
            EdgeCondition condition = new EdgeCondition();
            condition.setSensor(lookup(sensors, c.trigger.getText(), "Capteur"));
            condition.setEdge(EDGE.valueOf(c.edge.getText()));
            return condition;
        }
        if (ctx instanceof ArduinomlParser.ThresholdConditionContext) {
            ArduinomlParser.ThresholdConditionContext c = (ArduinomlParser.ThresholdConditionContext) ctx;
            ThresholdCondition condition = new ThresholdCondition();
            condition.setSensor(lookup(sensors, c.trigger.getText(), "Capteur"));
            condition.setComparator(comparator(c.comparator().getText()));
            condition.setThreshold(Integer.parseInt(c.threshold.getText()));
            return condition;
        }
        if (ctx instanceof ArduinomlParser.AndConditionContext) {
            ArduinomlParser.AndConditionContext c = (ArduinomlParser.AndConditionContext) ctx;
            return binary(LogicalOperator.AND, buildCondition(c.left), buildCondition(c.right));
        }
        if (ctx instanceof ArduinomlParser.OrConditionContext) {
            ArduinomlParser.OrConditionContext c = (ArduinomlParser.OrConditionContext) ctx;
            return binary(LogicalOperator.OR, buildCondition(c.left), buildCondition(c.right));
        }
        if (ctx instanceof ArduinomlParser.NotConditionContext) {
            NotCondition condition = new NotCondition();
            condition.setCondition(buildCondition(((ArduinomlParser.NotConditionContext) ctx).condition()));
            return condition;
        }
        if (ctx instanceof ArduinomlParser.ParenConditionContext) {
            return buildCondition(((ArduinomlParser.ParenConditionContext) ctx).condition());
        }
        throw new IllegalStateException("Unknown condition: " + ctx.getText());
    }

    private static Comparator comparator(String symbol) {
        for (Comparator comparator : Comparator.values())
            if (comparator.getSymbol().equals(symbol)) return comparator;
        throw new IllegalStateException("Unknown comparator: " + symbol);
    }

    private BinaryCondition binary(LogicalOperator operator, Condition left, Condition right) {
        BinaryCondition condition = new BinaryCondition();
        condition.setOperator(operator);
        condition.setLeftCondition(left);
        condition.setRightCondition(right);
        return condition;
    }

    @Override
    public void enterInitial(ArduinomlParser.InitialContext ctx) {
        this.theApp.setInitial(this.currentState);
    }

}
