package FiveStage
import chisel3._
import chisel3.util._
import chisel3.experimental.MultiIOModule


class Writeback() extends MultiIOModule {
	
	val io = IO(
		new Bundle {
			val in = new Bundle {
				val ALUResult = Input(UInt(32.W))
				val DMEMData = Input(UInt(32.W))
				val controlSignals = Input(new ControlSignals)
				val writeAddress = Input(UInt(32.W))
			}
			val out = new Bundle {
				val rdData = Output(UInt(32.W))
				val controlSignals = Output(new ControlSignals)
				val writeAddress = Output(UInt(32.W))
			}
		}
	)
	
	when(io.in.controlSignals.memRead) {
		// is LW, send data from DMEM to rd
		io.out.rdData := io.in.DMEMData
	}.otherwise {
		// send ALU result to rd
		io.out.rdData := io.in.ALUResult
	}
	io.out.controlSignals := io.in.controlSignals
	io.out.writeAddress := io.in.writeAddress
}
