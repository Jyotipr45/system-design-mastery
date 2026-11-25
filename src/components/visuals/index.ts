import { ClassDiagram } from './ClassDiagram'
import { Flow } from './Flow'
import { Sequence } from './Sequence'
import { StateMachine } from './StateMachine'
import { RaceConditionSim } from './RaceConditionSim'
import { ParkingLotSim } from './ParkingLotSim'
import { TokenBucketSim } from './TokenBucketSim'
import { LRUCacheSim } from './LRUCacheSim'
import { ConsistentHashRing } from './ConsistentHashRing'
import { BloomFilterSim } from './BloomFilterSim'
import { NinesCalculator, EstimationCalculator, LatencyLadder, CapTriangle } from './Calculators'

export const visuals = {
  ClassDiagram, Flow, Sequence, StateMachine,
  RaceConditionSim, ParkingLotSim, TokenBucketSim, LRUCacheSim,
  ConsistentHashRing, BloomFilterSim, NinesCalculator, EstimationCalculator, LatencyLadder, CapTriangle,
}
