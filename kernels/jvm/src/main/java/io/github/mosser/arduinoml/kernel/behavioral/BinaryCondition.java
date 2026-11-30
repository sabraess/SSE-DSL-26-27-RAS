package io.github.mosser.arduinoml.kernel.behavioral;

import io.github.mosser.arduinoml.kernel.generator.Visitor;

import java.util.List;

/**
 * Condition binaire : combine exactement 2 conditions avec AND ou OR.
 * Pour en combiner plus, on imbrique : a AND b AND c = AND(a, AND(b, c)).
 */
public class BinaryCondition extends Condition {

	private LogicalOperator operator;
	private Condition leftCondition;
	private Condition rightCondition;

	public LogicalOperator getOperator() {
		return operator;
	}

	public void setOperator(LogicalOperator operator) {
		this.operator = operator;
	}

	public Condition getLeftCondition() {
		return leftCondition;
	}

	public void setLeftCondition(Condition leftCondition) {
		this.leftCondition = leftCondition;
	}

	public Condition getRightCondition() {
		return rightCondition;
	}

	public void setRightCondition(Condition rightCondition) {
		this.rightCondition = rightCondition;
	}

	@Override
	public void accept(Visitor visitor) {
		visitor.visit(this);
	}
}
