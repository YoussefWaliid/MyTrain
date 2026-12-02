package com.example.data.metro

import com.example.data.local.DelayReportEntity
import com.example.data.repository.TimetableRepository
import com.example.model.JourneyLeg
import com.example.model.MetroLine
import com.example.model.MetroStation
import com.example.model.MultimodalJourneyOption
import com.example.model.Station
import com.example.utils.TimeUtils
import java.util.PriorityQueue

/**
 * Calculates step-by-step journeys, transfer instructions, exact times, and fares across:
 * - Metro -> Metro (across Cairo Metro Lines 1, 2, and 3)
 * - Train -> Metro (e.g. Abu Zaabal -> 23 July / El-Marg -> Metro Line 1 -> Line 2 -> Dokki)
 * - Metro -> Train (e.g. Cairo Metro -> El-Marg / 23 July -> Train to Abu Zaabal / Shebeen El-Qanater)
 */
object MultimodalRoutePlanner {

    private data class Edge(
        val toStationId: String,
        val toBranchId: String,
        val toLine: MetroLine,
        val minutes: Int,
        val isTransfer: Boolean
    )

    private data class StateNode(
        val stationId: String,
        val branchId: String,
        val line: MetroLine
    )

    private data class QueueItem(
        val state: StateNode,
        val costScore: Double,
        val totalMinutes: Int,
        val transfers: Int,
        val viaSameStationId: String? = null
    ) : Comparable<QueueItem> {
        override fun compareTo(other: QueueItem): Int = costScore.compareTo(other.costScore)
    }

    private data class MetroPath(
        val totalMinutes: Int,
        val totalStops: Int,
        val transfers: Int,
        val segments: List<MetroSegment>
    )

    private data class MetroSegment(
        val line: MetroLine,
        val directionLabelAr: String,
        val directionLabelEn: String,
        val stops: List<MetroStation>,
        val durationMinutes: Int
    )

    fun planJourney(
        originId: String,
        destinationId: String,
        timetableRepo: TimetableRepository,
        delayReports: List<DelayReportEntity> = emptyList(),
        nowMinutes: Int = TimeUtils.currentMinutesOfDay(),
        upcomingOnly: Boolean = true
    ): List<MultimodalJourneyOption> {
        if (originId == destinationId) return emptyList()

        val railStations = timetableRepo.timetable.value.stations
        val originRail = railStations.firstOrNull { it.id == originId }
        val destRail = railStations.firstOrNull { it.id == destinationId }
        val originMetro = CairoMetroNetwork.stationsMap[originId]
        val destMetro = CairoMetroNetwork.stationsMap[destinationId]

        return when {
            // Metro -> Metro
            originMetro != null && destMetro != null -> {
                planMetroOnly(originMetro, destMetro, nowMinutes)
            }
            // Train -> Metro (transfer at 23 July <-> New El-Marg / El-Marg)
            originRail != null && destMetro != null -> {
                planRailToMetro(originRail, destMetro, timetableRepo, delayReports, nowMinutes, upcomingOnly)
            }
            // Metro -> Train (transfer at El-Marg / New El-Marg <-> 23 July)
            originMetro != null && destRail != null -> {
                planMetroToRail(originMetro, destRail, timetableRepo, delayReports, nowMinutes, upcomingOnly)
            }
            else -> emptyList()
        }
    }

    private fun planMetroOnly(
        origin: MetroStation,
        destination: MetroStation,
        nowMinutes: Int
    ): List<MultimodalJourneyOption> {
        val path = findShortestMetroPath(origin.id, destination.id) ?: return emptyList()
        var cursorMin = nowMinutes
        val legs = mutableListOf<JourneyLeg>()

        path.segments.forEachIndexed { idx, seg ->
            if (idx > 0) {
                val prevEnd = path.segments[idx - 1].stops.last()
                val transferStation = seg.stops.first()
                legs += JourneyLeg.TransferLeg(
                    titleAr = "تبديل في محطة ${transferStation.nameAr}",
                    titleEn = "Transfer at ${transferStation.nameEn}",
                    detailAr = "انزل في ${prevEnd.nameAr} وانتقل إلى رصيف ${seg.line.nameAr}",
                    detailEn = "Change platforms at ${transferStation.nameEn} for ${seg.line.nameEn}",
                    durationMinutes = CairoMetroNetwork.INTERCHANGE_TRANSFER_MINUTES,
                    fromNameAr = prevEnd.nameAr,
                    fromNameEn = prevEnd.nameEn,
                    toNameAr = transferStation.nameAr,
                    toNameEn = transferStation.nameEn
                )
                cursorMin += CairoMetroNetwork.INTERCHANGE_TRANSFER_MINUTES
            }
            val dep24 = formatMinutesAs24Hour(cursorMin)
            val arr24 = formatMinutesAs24Hour(cursorMin + seg.durationMinutes)
            legs += JourneyLeg.MetroLeg(
                line = seg.line,
                directionLabelAr = seg.directionLabelAr,
                directionLabelEn = seg.directionLabelEn,
                startStation = seg.stops.first(),
                endStation = seg.stops.last(),
                stops = seg.stops,
                depTime24 = dep24,
                arrTime24 = arr24,
                durationMinutes = seg.durationMinutes
            )
            cursorMin += seg.durationMinutes
        }

        val metroFare = CairoMetroNetwork.calculateMetroFareEgp(path.totalStops)
        return listOf(
            MultimodalJourneyOption(
                id = "metro_${origin.id}_${destination.id}",
                originNameAr = origin.nameAr,
                originNameEn = origin.nameEn,
                destinationNameAr = destination.nameAr,
                destinationNameEn = destination.nameEn,
                depTime24 = formatMinutesAs24Hour(nowMinutes),
                arrTime24 = formatMinutesAs24Hour(nowMinutes + path.totalMinutes),
                totalDurationMinutes = path.totalMinutes,
                railFareEgp = 0,
                metroFareEgp = metroFare,
                totalFareEgp = metroFare,
                totalMetroStops = path.totalStops,
                transferCount = path.transfers,
                legs = legs,
                isUpcomingToday = true,
                minutesUntilDeparture = 0
            )
        )
    }

    private fun planRailToMetro(
        originRail: Station,
        destMetro: MetroStation,
        timetableRepo: TimetableRepository,
        delayReports: List<DelayReportEntity>,
        nowMinutes: Int,
        upcomingOnly: Boolean
    ): List<MultimodalJourneyOption> {
        val metroEntryId = chooseBestMetroEntryForMarg(destMetro.id)
        val metroEntry = CairoMetroNetwork.stationsMap[metroEntryId] ?: return emptyList()
        val july23 = timetableRepo.timetable.value.stations.firstOrNull { it.id == "july_23" } ?: return emptyList()

        // If user starts at 23 July itself, walk directly to Metro without waiting for a train
        if (originRail.id == "july_23") {
            val metroPath = findShortestMetroPath(metroEntry.id, destMetro.id) ?: return emptyList()
            val legs = mutableListOf<JourneyLeg>()
            var cursor = nowMinutes
            legs += JourneyLeg.TransferLeg(
                titleAr = "المشي إلى محطة مترو ${metroEntry.nameAr}",
                titleEn = "Walk to ${metroEntry.nameEn} Metro",
                detailAr = "انتقل سيراً من محطة 23 يوليو إلى مترو ${metroEntry.nameAr}",
                detailEn = "Short walk from 23 July station to ${metroEntry.nameEn} Metro",
                durationMinutes = CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES,
                fromNameAr = originRail.name,
                fromNameEn = originRail.nameEn,
                toNameAr = metroEntry.nameAr,
                toNameEn = metroEntry.nameEn
            )
            cursor += CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES
            appendMetroSegmentsToLegs(metroPath, cursor, legs)
            val totalMin = CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES + metroPath.totalMinutes
            val metroFare = CairoMetroNetwork.calculateMetroFareEgp(metroPath.totalStops)
            return listOf(
                MultimodalJourneyOption(
                    id = "walk_metro_${destMetro.id}",
                    originNameAr = originRail.name,
                    originNameEn = originRail.nameEn,
                    destinationNameAr = destMetro.nameAr,
                    destinationNameEn = destMetro.nameEn,
                    depTime24 = formatMinutesAs24Hour(nowMinutes),
                    arrTime24 = formatMinutesAs24Hour(nowMinutes + totalMin),
                    totalDurationMinutes = totalMin,
                    railFareEgp = 0,
                    metroFareEgp = metroFare,
                    totalFareEgp = metroFare,
                    totalMetroStops = metroPath.totalStops,
                    transferCount = 1 + metroPath.transfers,
                    legs = legs
                )
            )
        }

        var trains = timetableRepo.searchTrips(
            startStationId = originRail.id,
            endStationId = july23.id,
            upcomingOnly = upcomingOnly,
            delayReports = delayReports,
            nowMinutes = nowMinutes
        )
        if (trains.isEmpty() && upcomingOnly) {
            trains = timetableRepo.searchTrips(
                startStationId = originRail.id,
                endStationId = july23.id,
                upcomingOnly = false,
                delayReports = delayReports,
                nowMinutes = nowMinutes
            )
        }
        if (trains.isEmpty()) return emptyList()

        val metroPath = if (destMetro.id == metroEntry.id) {
            MetroPath(0, 0, 0, emptyList())
        } else {
            findShortestMetroPath(metroEntry.id, destMetro.id) ?: return emptyList()
        }

        val metroFare = CairoMetroNetwork.calculateMetroFareEgp(metroPath.totalStops)
        return trains.take(8).map { train ->
            val railArrMin = TimeUtils.parseMinutesOfDay(train.arrTime) ?: nowMinutes
            val legs = mutableListOf<JourneyLeg>()
            legs += JourneyLeg.RailLeg(
                trainId = train.trainId,
                serviceSpeed = train.serviceSpeed,
                startStation = train.startStation,
                endStation = train.endStation,
                depTime24 = train.depTime,
                arrTime24 = train.arrTime,
                durationMinutes = train.durationMinutes,
                stopCount = train.stopCount,
                fareEgp = train.fareEgp,
                stationsPassed = train.stationOrder.subList(train.startIndex, train.endIndex + 1)
            )
            legs += JourneyLeg.TransferLeg(
                titleAr = "النزول في المرج (23 يوليو) وركوب المترو",
                titleEn = "Transfer from 23 July to ${metroEntry.nameEn} Metro",
                detailAr = "انزل آخر الخط في 23 يوليو واتجه لرصيف مترو ${metroEntry.nameAr} (الخط الأول)",
                detailEn = "Walk from 23 July rail terminal to ${metroEntry.nameEn} Metro (Line 1)",
                durationMinutes = CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES,
                fromNameAr = july23.name,
                fromNameEn = july23.nameEn,
                toNameAr = metroEntry.nameAr,
                toNameEn = metroEntry.nameEn
            )

            var cursor = railArrMin + CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES
            appendMetroSegmentsToLegs(metroPath, cursor, legs)

            val totalDuration = train.durationMinutes + CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES + metroPath.totalMinutes
            val depMin = TimeUtils.parseMinutesOfDay(train.depTime) ?: nowMinutes
            val finalArr24 = formatMinutesAs24Hour(depMin + totalDuration)

            MultimodalJourneyOption(
                id = "rail_${train.trainId}_${originRail.id}_${destMetro.id}",
                originNameAr = originRail.name,
                originNameEn = originRail.nameEn,
                destinationNameAr = destMetro.nameAr,
                destinationNameEn = destMetro.nameEn,
                depTime24 = train.depTime,
                arrTime24 = finalArr24,
                totalDurationMinutes = totalDuration,
                railFareEgp = train.fareEgp,
                metroFareEgp = metroFare,
                totalFareEgp = train.fareEgp + metroFare,
                totalMetroStops = metroPath.totalStops,
                transferCount = (if (metroPath.segments.isNotEmpty()) 1 else 0) + metroPath.transfers,
                legs = legs,
                isUpcomingToday = !train.isPastToday,
                minutesUntilDeparture = train.minutesUntilDeparture
            )
        }
    }

    private fun planMetroToRail(
        originMetro: MetroStation,
        destRail: Station,
        timetableRepo: TimetableRepository,
        delayReports: List<DelayReportEntity>,
        nowMinutes: Int,
        upcomingOnly: Boolean
    ): List<MultimodalJourneyOption> {
        val metroExitId = chooseBestMetroEntryForMarg(originMetro.id)
        val metroExit = CairoMetroNetwork.stationsMap[metroExitId] ?: return emptyList()
        val july23 = timetableRepo.timetable.value.stations.firstOrNull { it.id == "july_23" } ?: return emptyList()

        val metroPath = if (originMetro.id == metroExit.id) {
            MetroPath(0, 0, 0, emptyList())
        } else {
            findShortestMetroPath(originMetro.id, metroExit.id) ?: return emptyList()
        }

        // If user wants to reach 23 July itself
        if (destRail.id == "july_23") {
            val legs = mutableListOf<JourneyLeg>()
            appendMetroSegmentsToLegs(metroPath, nowMinutes, legs)
            legs += JourneyLeg.TransferLeg(
                titleAr = "الخروج إلى محطة 23 يوليو",
                titleEn = "Walk to 23 July Station",
                detailAr = "تخرج من محطة مترو ${metroExit.nameAr} إلى محطة قطار 23 يوليو",
                detailEn = "Short walk to 23 July railway station",
                durationMinutes = CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES,
                fromNameAr = metroExit.nameAr,
                fromNameEn = metroExit.nameEn,
                toNameAr = destRail.name,
                toNameEn = destRail.nameEn
            )
            val totalMin = metroPath.totalMinutes + CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES
            val metroFare = CairoMetroNetwork.calculateMetroFareEgp(metroPath.totalStops)
            return listOf(
                MultimodalJourneyOption(
                    id = "metro_walk_${originMetro.id}",
                    originNameAr = originMetro.nameAr,
                    originNameEn = originMetro.nameEn,
                    destinationNameAr = destRail.name,
                    destinationNameEn = destRail.nameEn,
                    depTime24 = formatMinutesAs24Hour(nowMinutes),
                    arrTime24 = formatMinutesAs24Hour(nowMinutes + totalMin),
                    totalDurationMinutes = totalMin,
                    railFareEgp = 0,
                    metroFareEgp = metroFare,
                    totalFareEgp = metroFare,
                    totalMetroStops = metroPath.totalStops,
                    transferCount = 1 + metroPath.transfers,
                    legs = legs
                )
            )
        }

        val arriveAtRailStationMin = nowMinutes + metroPath.totalMinutes + CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES
        var connectingTrains = timetableRepo.searchTrips(
            startStationId = july23.id,
            endStationId = destRail.id,
            upcomingOnly = upcomingOnly,
            delayReports = delayReports,
            nowMinutes = if (upcomingOnly) arriveAtRailStationMin else nowMinutes
        )
        if (connectingTrains.isEmpty()) {
            connectingTrains = timetableRepo.searchTrips(
                startStationId = july23.id,
                endStationId = destRail.id,
                upcomingOnly = false,
                delayReports = delayReports,
                nowMinutes = nowMinutes
            )
        }
        if (connectingTrains.isEmpty()) return emptyList()

        val metroFare = CairoMetroNetwork.calculateMetroFareEgp(metroPath.totalStops)
        return connectingTrains.take(6).map { train ->
            val trainDepMin = TimeUtils.parseMinutesOfDay(train.depTime) ?: arriveAtRailStationMin
            // Back-calculate ideal Metro departure so user doesn't wait unnecessarily long at 23 July
            val idealMetroStartMin = if (trainDepMin >= arriveAtRailStationMin) {
                (trainDepMin - CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES - metroPath.totalMinutes)
                    .coerceAtLeast(nowMinutes)
            } else {
                nowMinutes
            }

            val legs = mutableListOf<JourneyLeg>()
            appendMetroSegmentsToLegs(metroPath, idealMetroStartMin, legs)
            val waitAtTransferMin = (trainDepMin - (idealMetroStartMin + metroPath.totalMinutes))
                .coerceAtLeast(CairoMetroNetwork.RAIL_TO_METRO_TRANSFER_MINUTES)

            legs += JourneyLeg.TransferLeg(
                titleAr = "التحويل من المترو إلى قطار ${train.trainId}",
                titleEn = "Transfer from Metro to Train ${train.trainId}",
                detailAr = "انزل في ${metroExit.nameAr} وتوجه لمحطة 23 يوليو لركوب قطار ${train.trainId} (${TimeUtils.formatTo12Hour(train.depTime, true)})",
                detailEn = "Exit at ${metroExit.nameEn} and board Train ${train.trainId} at 23 July (${TimeUtils.formatTo12Hour(train.depTime, false)})",
                durationMinutes = waitAtTransferMin,
                fromNameAr = metroExit.nameAr,
                fromNameEn = metroExit.nameEn,
                toNameAr = july23.name,
                toNameEn = july23.nameEn
            )
            legs += JourneyLeg.RailLeg(
                trainId = train.trainId,
                serviceSpeed = train.serviceSpeed,
                startStation = train.startStation,
                endStation = train.endStation,
                depTime24 = train.depTime,
                arrTime24 = train.arrTime,
                durationMinutes = train.durationMinutes,
                stopCount = train.stopCount,
                fareEgp = train.fareEgp,
                stationsPassed = train.stationOrder.subList(train.startIndex, train.endIndex + 1)
            )

            val totalDuration = metroPath.totalMinutes + waitAtTransferMin + train.durationMinutes
            val dep24 = formatMinutesAs24Hour(idealMetroStartMin)
            MultimodalJourneyOption(
                id = "metro_rail_${originMetro.id}_${train.trainId}",
                originNameAr = originMetro.nameAr,
                originNameEn = originMetro.nameEn,
                destinationNameAr = destRail.name,
                destinationNameEn = destRail.nameEn,
                depTime24 = dep24,
                arrTime24 = train.arrTime,
                totalDurationMinutes = totalDuration,
                railFareEgp = train.fareEgp,
                metroFareEgp = metroFare,
                totalFareEgp = train.fareEgp + metroFare,
                totalMetroStops = metroPath.totalStops,
                transferCount = 1 + metroPath.transfers,
                legs = legs,
                isUpcomingToday = !train.isPastToday,
                minutesUntilDeparture = (idealMetroStartMin - nowMinutes).coerceAtLeast(0)
            )
        }
    }

    private fun chooseBestMetroEntryForMarg(otherMetroStationId: String): String {
        // Right next to 23 July terminal: New El-Marg is directly beside 23 July bridge;
        // if user specifically chose El-Marg or New El-Marg as destination, target the appropriate node.
        return if (otherMetroStationId == "m_new_el_marg") "m_el_marg" else "m_new_el_marg"
    }

    private fun appendMetroSegmentsToLegs(
        metroPath: MetroPath,
        startMinutes: Int,
        outLegs: MutableList<JourneyLeg>
    ) {
        var cursor = startMinutes
        metroPath.segments.forEachIndexed { idx, seg ->
            if (idx > 0) {
                val prevEnd = metroPath.segments[idx - 1].stops.last()
                val transferStation = seg.stops.first()
                outLegs += JourneyLeg.TransferLeg(
                    titleAr = "تبديل في محطة ${transferStation.nameAr}",
                    titleEn = "Transfer at ${transferStation.nameEn}",
                    detailAr = "انتقل داخل محطة ${transferStation.nameAr} إلى ${seg.line.nameAr}",
                    detailEn = "Change platforms inside ${transferStation.nameEn} to ${seg.line.nameEn}",
                    durationMinutes = CairoMetroNetwork.INTERCHANGE_TRANSFER_MINUTES,
                    fromNameAr = prevEnd.nameAr,
                    fromNameEn = prevEnd.nameEn,
                    toNameAr = transferStation.nameAr,
                    toNameEn = transferStation.nameEn
                )
                cursor += CairoMetroNetwork.INTERCHANGE_TRANSFER_MINUTES
            }
            val dep24 = formatMinutesAs24Hour(cursor)
            val arr24 = formatMinutesAs24Hour(cursor + seg.durationMinutes)
            outLegs += JourneyLeg.MetroLeg(
                line = seg.line,
                directionLabelAr = seg.directionLabelAr,
                directionLabelEn = seg.directionLabelEn,
                startStation = seg.stops.first(),
                endStation = seg.stops.last(),
                stops = seg.stops,
                depTime24 = dep24,
                arrTime24 = arr24,
                durationMinutes = seg.durationMinutes
            )
            cursor += seg.durationMinutes
        }
    }

    /**
     * Finds the shortest time + minimum-transfer Metro path using Dijkstra over (station, branch) states.
     */
    private fun findShortestMetroPath(startId: String, endId: String): MetroPath? {
        if (startId == endId) return MetroPath(0, 0, 0, emptyList())
        val segmentsList = CairoMetroNetwork.getLineSegments()

        // Build adjacency list over StateNodes
        val adj = mutableMapOf<StateNode, MutableList<Edge>>()
        val branchesByStation = mutableMapOf<String, MutableList<Pair<String, MetroLine>>>()

        for ((segKey, ids) in segmentsList) {
            ids.forEach { stId ->
                branchesByStation.getOrPut(stId) { mutableListOf() }.add(segKey.branchId to segKey.metroLine)
            }
            for (i in 0 until ids.lastIndex) {
                val a = StateNode(ids[i], segKey.branchId, segKey.metroLine)
                val b = StateNode(ids[i + 1], segKey.branchId, segKey.metroLine)
                adj.getOrPut(a) { mutableListOf() }.add(
                    Edge(b.stationId, b.branchId, b.line, CairoMetroNetwork.METRO_MINUTES_PER_STOP, isTransfer = false)
                )
                adj.getOrPut(b) { mutableListOf() }.add(
                    Edge(a.stationId, a.branchId, a.line, CairoMetroNetwork.METRO_MINUTES_PER_STOP, isTransfer = false)
                )
            }
        }

        // Add transfer edges between branches/lines at shared stations (interchanges + Kit Kat fork)
        for ((stId, branches) in branchesByStation) {
            if (branches.size > 1) {
                for (i in branches.indices) {
                    for (j in branches.indices) {
                        if (i == j) continue
                        val from = StateNode(stId, branches[i].first, branches[i].second)
                        val to = StateNode(stId, branches[j].first, branches[j].second)
                        // Continuous Line 3 Trunk <-> North/South branch through Kit Kat has shorter transfer or direct continuation
                        val isTrunkToBranch = from.line == MetroLine.LINE_3 && to.line == MetroLine.LINE_3 &&
                            (from.branchId == "L3_TRUNK" || to.branchId == "L3_TRUNK")
                        val transferCost = if (isTrunkToBranch) 0 else CairoMetroNetwork.INTERCHANGE_TRANSFER_MINUTES
                        adj.getOrPut(from) { mutableListOf() }.add(
                            Edge(to.stationId, to.branchId, to.line, transferCost, isTransfer = !isTrunkToBranch)
                        )
                    }
                }
            }
        }

        val startBranches = branchesByStation[startId] ?: return null
        val dist = mutableMapOf<StateNode, Double>()
        val prev = mutableMapOf<StateNode, StateNode>()
        val pq = PriorityQueue<QueueItem>()

        for ((branchId, line) in startBranches) {
            val startState = StateNode(startId, branchId, line)
            dist[startState] = 0.0
            pq.add(QueueItem(startState, 0.0, 0, 0))
        }

        var goalState: StateNode? = null
        var goalMinutes = 0
        var goalTransfers = 0

        while (pq.isNotEmpty()) {
            val cur = pq.poll() ?: break
            if (cur.costScore > (dist[cur.state] ?: Double.MAX_VALUE)) continue
            if (cur.state.stationId == endId) {
                goalState = cur.state
                goalMinutes = cur.totalMinutes
                goalTransfers = cur.transfers
                break
            }

            for (edge in adj[cur.state].orEmpty()) {
                val isSameStationHop = edge.toStationId == cur.state.stationId
                if (isSameStationHop && cur.viaSameStationId == cur.state.stationId) continue

                val next = StateNode(edge.toStationId, edge.toBranchId, edge.toLine)
                val nextTransfers = cur.transfers + if (edge.isTransfer) 1 else 0
                val nextMinutes = cur.totalMinutes + edge.minutes
                // Tiny penalty (0.5) per transfer to prefer single-transfer routes when travel times tie
                val nextScore = nextMinutes.toDouble() + nextTransfers * 0.5
                if (nextScore < (dist[next] ?: Double.MAX_VALUE)) {
                    dist[next] = nextScore
                    prev[next] = cur.state
                    pq.add(
                        QueueItem(
                            state = next,
                            costScore = nextScore,
                            totalMinutes = nextMinutes,
                            transfers = nextTransfers,
                            viaSameStationId = if (isSameStationHop) cur.state.stationId else null
                        )
                    )
                }
            }
        }

        val finalState = goalState ?: return null
        val chain = mutableListOf<StateNode>()
        var cursor: StateNode? = finalState
        while (cursor != null) {
            chain += cursor
            cursor = prev[cursor]
        }
        chain.reverse()

        // Group consecutive states on the same MetroLine (or same continuous Line 3 branch) into MetroSegments
        val segments = mutableListOf<MetroSegment>()
        var curLine = chain.first().line
        var curBranch = chain.first().branchId
        var curStops = mutableListOf<MetroStation>()
        var totalStops = 0

        for (node in chain) {
            val stObj = CairoMetroNetwork.stationsMap[node.stationId] ?: continue
            val isKitKatBranchSwitch = node.line == MetroLine.LINE_3 && curLine == MetroLine.LINE_3 &&
                ((curBranch == "L3_NORTH" && node.branchId == "L3_SOUTH") ||
                    (curBranch == "L3_SOUTH" && node.branchId == "L3_NORTH"))

            if (node.line != curLine || isKitKatBranchSwitch) {
                if (curStops.size >= 2) {
                    val stopCnt = curStops.size - 1
                    totalStops += stopCnt
                    segments += buildSegment(curLine, curStops, stopCnt * CairoMetroNetwork.METRO_MINUTES_PER_STOP)
                }
                curLine = node.line
                curBranch = node.branchId
                curStops = mutableListOf(stObj)
            } else {
                curBranch = node.branchId
                if (curStops.lastOrNull()?.id != stObj.id) {
                    curStops += stObj
                }
            }
        }
        if (curStops.size >= 2) {
            val stopCnt = curStops.size - 1
            totalStops += stopCnt
            segments += buildSegment(curLine, curStops, stopCnt * CairoMetroNetwork.METRO_MINUTES_PER_STOP)
        }

        val actualTransfers = (segments.size - 1).coerceAtLeast(0)
        return MetroPath(
            totalMinutes = goalMinutes,
            totalStops = totalStops,
            transfers = actualTransfers.coerceAtLeast(goalTransfers),
            segments = segments
        )
    }

    private fun buildSegment(
        line: MetroLine,
        stops: List<MetroStation>,
        durationMinutes: Int
    ): MetroSegment {
        val dirAr = "اتجاه ${stops.last().nameAr}"
        val dirEn = "Towards ${stops.last().nameEn}"
        return MetroSegment(
            line = line,
            directionLabelAr = dirAr,
            directionLabelEn = dirEn,
            stops = stops,
            durationMinutes = durationMinutes
        )
    }

    fun formatMinutesAs24Hour(totalMinutes: Int): String {
        val normalized = ((totalMinutes % (24 * 60)) + (24 * 60)) % (24 * 60)
        return String.format("%02d:%02d", normalized / 60, normalized % 60)
    }
}
