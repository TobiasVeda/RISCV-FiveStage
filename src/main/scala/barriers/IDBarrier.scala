package FiveStage

import chisel3._
import chisel3.core.Input
import chisel3.experimental.MultiIOModule
import chisel3.experimental._


class IDBarrier extends MultiIOModule {

	val io = IO(
		new Bundle {
			val in = new Bundle {
				val op1 = Input(UInt(32.W))	// register or PC
				val op2 = Input(UInt(32.W))	// register or immediate
				val operation = Input(UInt(4.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W))
				val rs2 = Input(UInt(32.W)) // needed for SW in MEM
			}
			val out = new Bundle {
				val op1 = Output(UInt(32.W))	// register or PC
				val op2 = Output(UInt(32.W))	// register or immediate
				val operation = Output(UInt(4.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
				val rs2 = Output(UInt(32.W)) // needed for SW in MEM
			}
		}
	)

	// delay by storing in register and connecting register to io.out
	// takes one cycle to access/update register
	val op1DelayRegister = RegInit(0.U(32.W))
	val op2DelayRegister = RegInit(0.U(32.W))
	val operationDelayRegister = RegInit(0.U(4.W))
	val controlSignalDelayRegister = RegInit(0.U.asTypeOf(new ControlSignals))
	val writeAddressDelayRegister = RegInit(0.U(32.W))
	val rs2DelayRegister = RegInit(0.U(32.W))
	
	op1DelayRegister := io.in.op1
	op2DelayRegister := io.in.op2
	operationDelayRegister := io.in.operation
	controlSignalDelayRegister := io.in.controlSignals
	writeAddressDelayRegister := io.in.writeAddress
	rs2DelayRegister := io.in.rs2
	
	io.out.op1 := op1DelayRegister
	io.out.op2 := op2DelayRegister
	io.out.operation := operationDelayRegister
	io.out.controlSignals := controlSignalDelayRegister
	io.out.writeAddress := writeAddressDelayRegister
	io.out.rs2 := rs2DelayRegister
}
