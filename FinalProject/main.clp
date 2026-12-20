/*
** November 9, 2026
** Jonny Tang
** 
** This is the main file for the Electronic Active Filter Expert System.
** 
** Required files:
** utilities_v5.clp
** CircuitGraphics.java (compiled, and on the Jess classpath)
** helpers.clp
** 
** Experts:
** Haiming Tang, EE masters and works in the industry for circuit and chip design.
** 
** General algorithm approach:
** The expert system uses both forward and backward chaining.
** Backward chaining is used as the primary reasoning method, determining which questions to ask the user.
** Then, forward chaining is used to supplement new facts from given facts to avoid asking redundant quesitons.
*/

(clear)
(reset)

(batch utilities_v5.clp)
(batch helpers.clp)

/*
** Salience values for (1) the initial rule that explains what the expert is and (2) the rule that fires
** when the expert system doesn't know what circuit to recommend. Question order comes from
** left-hand-side patterns: a backward-chained pattern is sought only after the patterns before it match.
*/
(defglobal ?*INITIAL_SALIENCE* = 1000)
(defglobal ?*UNSURE_SALIENCE* = -1000)
(defglobal ?*SCHEMATIC_WIDTH* = 400)
(defglobal ?*SCHEMATIC_HEIGHT* = 300)

/*
** E12 mantissas shared by the stocked resistors and capacitors.
** Resistor scales run from 10 ohms through 1 megohm (largest part 8.2 megohms).
** Capacitor scales run from 100 picofarads through 1 microfarad (largest part 8.2 microfarads).
** PREFERRED_RESISTOR breaks ties by favoring a value near 10 kilohms.
*/
(defglobal ?*E12_BASES* = (create$ 1.0 1.2 1.5 1.8 2.2 2.7 3.3 3.9 4.7 5.6 6.8 8.2))
(defglobal ?*RESISTOR_SCALES* = (create$ 10.0 100.0 1000.0 10000.0 100000.0 1000000.0))
(defglobal ?*CAPACITOR_SCALES* = (create$ 1.0e-10 1.0e-9 1.0e-8 1.0e-7 1.0e-6))
(defglobal ?*PREFERRED_RESISTOR* = 10000.0)
(defglobal ?*DECADE_SCALE* = 10.0)
(defglobal ?*SCHEMATIC_FRAME* = nil)

/*
** SI prefixes for displayed component values. Each prefix matches the exponent
** at the same position. ENGINEERING_DECIMALS is how many digits remain after
** the decimal point once the prefix is applied. SI_EXPONENT_STEP is the
** distance between those prefixes.
*/
(defglobal ?*SI_EXPONENTS* = (create$ 12 9 6 3 0 -3 -6 -9 -12 -15))
(defglobal ?*SI_PREFIXES* = (create$ "T" "G" "M" "k" "" "m" "μ" "n" "p" "f"))
(defglobal ?*ENGINEERING_DECIMALS* = 2)
(defglobal ?*SI_EXPONENT_STEP* = 3)

(import java.awt.image.BufferedImage)
(import javax.swing.ImageIcon)
(import javax.swing.JFrame)
(import javax.swing.JLabel)
(import CircuitGraphics)

(do-backward-chaining lowPass)
(do-backward-chaining highPass)
(do-backward-chaining bandStop)
(do-backward-chaining bandPass)
(do-backward-chaining approximationType)
(do-backward-chaining order)
(do-backward-chaining cutoff)
(do-backward-chaining r1)
(do-backward-chaining c1)
(do-backward-chaining r2)
(do-backward-chaining c2)
(do-backward-chaining gain)
(do-backward-chaining calculateParts)
(do-backward-chaining shape) ; either cascading or Sallen-Key
(do-backward-chaining fewerThanThreeOpAmps)
(do-backward-chaining wideStopBand)
(do-backward-chaining BPShape)

/*
** =================================================
** INITIAL FACTS
** =================================================
*/
(deffacts E12 "Commonly found set of resistor and capacitor base values (E12)"
    (values ?*E12_BASES*) ; units: ohms or farads before a decade scale is applied
)

/*
** =================================================
** RULES
** =================================================
*/

/*
** These rules are the backward chaining rules. They determine the attributes necessary 
*/
(defrule needBandStop "checks if user wants a band-stop filter"
   (need-bandStop ?)
   (not (bandStop ?))
=>
   (bind ?ans (askYNU "Do you want your active filter to attenuate frequencies around a certain frequency and keep all others?"))
   (assert (bandStop ?ans))
)

(defrule needBandPass "checks if user wants a band-pass filter"
   (need-bandPass ?)
   (not (bandPass ?))
=>
   (bind ?ans (askYNU "Do you want your active filter to keep frequencies around a certain frequency and attenuate all others?"))
   (assert (bandPass ?ans))
)

(defrule needHighPass "checks if user wants a high-pass filter"
   (need-highPass ?)
   (not (highPass ?))
=>
   (bind ?ans (askYNU "Do you want your active filter to attenuate low frequencies and keep high frequencies?"))
   (assert (highPass ?ans))
)

(defrule needLowPass "checks if user wants a low-pass filter"
   (need-lowPass ?)
   (not (lowPass ?))
=>
   (bind ?ans (askYNU "Do you want your active filter to attenuate high frequencies and keep low frequencies?"))
   (assert (lowPass ?ans))
)

(defrule needFewerThanThreeOpAmps "checks if user has less than 3 op amps available"
   (need-fewerThanThreeOpAmps ?)
   (not (fewerThanThreeOpAmps ?))
=>
   (bind ?ans (askYNU "Are you willing to use three or more op-amps in your circuit?"))
   (if (eq ?ans y) then ; flips the answer as that is what the rule/pattern is for
      (bind ?ans n)
   else
      (bind ?ans y)
   )
   (assert (fewerThanThreeOpAmps ?ans))
)

(defrule needWideStopBand "chooses between parallel filters and the subtractive topology"
   (need-wideStopBand ?)
   (not (wideStopBand ?))
=>
   (bind ?ans (askYNU "Do you need a wide stopband with separately set lower and upper edges?"))
   (assert (wideStopBand ?ans))
)

(defrule needApproximationType "checks if user wants a butterworth filter"
   (need-approximationType ?)
   (not (approximationType ?))
=>
   (bind ?ans (askOptions "What filter approximation type do you want? 
   A. Butterworth
   B. Chebyshev
   C. Bessel
   D. I don't know
  " (create$ a b c d)))
   (if (= ?ans a) then 
      (assert (approximationType butterworth))
   )
   (if (= ?ans b) then
      (assert (approximationType chebyshev))
   )
   (if (= ?ans c) then
      (assert (approximationType bessel))
   ) 
   (if (= ?ans d) then
      (assert (tryApproximationsAgain))
   )
)

(defrule needOrder "asks for the order or routes unknown answers to specification collection"
   (need-order ?)
   (not (order ?))
=>
   (bind ?order (askNumber "Enter the filter order, or u if unknown:"))
   (if (eq ?order u) then
      (assert (needOrderCalculation))
   else
      (while (or (<= ?order 0) (neq ?order (round ?order)))
         (bind ?order (askNumber "Enter a positive whole-number order, or u if unknown:"))
         (if (eq ?order u) then
            (bind ?order 0)
         )
      ) ; while (or (<= ?order 0) (neq ?order (round ?order)))
      (if (> ?order 0) then
         (assert (order ?order))
      else
         (assert (needOrderCalculation))
      )
   ) ; if (eq ?order u) then
) ; defrule needOrder "asks for the order or routes unknown answers to specification collection"

(defrule needGain "asks for the gain"
   (need-gain ?)
   (not (gain ?))
=>
   (bind ?gain (askNumber "Enter the gain, or u if unknown:"))
   (assert (gain ?gain))
)

(defrule needShape "asks if the user wants a cascading circuit or Sallen Key"
   (need-shape ?)
   (not (shape ?))
   (or (explicit (lowPass y))
       (explicit (highPass y)))
=>
   (bind ?ans (askOptions "Which of the following do you prefer?
   A. Two first-order filters joined together (cascading)
   B. One second-order filter with a Sallen-Key topology
   C. Not sure
  " (create$ a b c)))
   (if (= ?ans a) then
      (assert (shape cascading))
   )
   (if (= ?ans b) then
      (assert (shape sallenKey))
   )
   (if (= ?ans c) then
      (assert (tryShapeAgain))
   ) ; if (= ?ans c)
) ; defrule needShape

(defrule needBPShape "asks which band-pass circuit tradeoff the user prefers"
   (need-BPShape ?)
   (not (BPShape ?))
   (bandPass y)
=>
   (bind ?ans (askOptions "Which band-pass circuit tradeoff do you prefer?
   A. Two op-amps: costs more, but uses fewer RC parts and is less sensitive to their tolerances
   B. One op-amp: costs less, but uses more RC parts and needs tighter component tolerances
  " (create$ a b)))
   (if (= ?ans a) then
      (assert (BPShape cascading))
   ) ; if (= ?ans a)
   (if (= ?ans b) then
      (assert (BPShape sallenKey))
   ) ; if (= ?ans b)
) ; defrule needBPShape

(defrule askLowPassOrderSpecifications "collects low-pass values used to calculate filter order"
   (needOrderCalculation)
   (explicit (lowPass y))
   (not (passbandEdge ?))
=>
   (bind ?passbandAttenuation (askNumber "Maximum passband attenuation Ap (dB):"))
   (bind ?stopbandAttenuation (askNumber "Minimum stopband attenuation As (dB):"))
   (bind ?passbandEdge (askNumber "Passband edge frequency fp (Hz):"))
   (bind ?stopbandEdge (askNumber "Stopband edge frequency fs (Hz):"))

   (if (or (eq ?passbandAttenuation u)
           (eq ?stopbandAttenuation u)
           (eq ?passbandEdge u)
           (eq ?stopbandEdge u)) then
      (assert (order unknown))
   else
      (while (or (<= ?passbandAttenuation 0)
                 (<= ?stopbandAttenuation ?passbandAttenuation)
                 (<= ?passbandEdge 0)
                 (<= ?stopbandEdge ?passbandEdge))
         (print "Values must satisfy 0 < Ap < As and 0 < fp < fs for a low-pass filter." crlf)
         (bind ?passbandAttenuation (askNumber "Maximum passband attenuation Ap (dB):"))
         (bind ?stopbandAttenuation (askNumber "Minimum stopband attenuation As (dB):"))
         (bind ?passbandEdge (askNumber "Passband edge frequency fp (Hz):"))
         (bind ?stopbandEdge (askNumber "Stopband edge frequency fs (Hz):"))
      ) ; while (or (<= ?passbandAttenuation 0) ...

      (assert (passbandAttenuation ?passbandAttenuation))
      (assert (stopbandAttenuation ?stopbandAttenuation))
      (assert (passbandEdge ?passbandEdge))
      (assert (stopbandEdge ?stopbandEdge))
   ) ; if (or (eq ?passbandAttenuation u) ...
) ; defrule askLowPassOrderSpecifications "collects low-pass values used to calculate filter order"

(defrule askHighPassOrderSpecifications "collects high-pass values used to calculate filter order"
   (needOrderCalculation)
   (explicit (highPass y))
   (not (passbandEdge ?))
=>
   (bind ?passbandAttenuation (askNumber "Maximum passband attenuation Ap (dB):"))
   (bind ?stopbandAttenuation (askNumber "Minimum stopband attenuation As (dB):"))
   (bind ?passbandEdge (askNumber "Passband edge frequency fp (Hz):"))
   (bind ?stopbandEdge (askNumber "Stopband edge frequency fs (Hz):"))

   (if (or (eq ?passbandAttenuation u)
           (eq ?stopbandAttenuation u)
           (eq ?passbandEdge u)
           (eq ?stopbandEdge u)) then
      (assert (order unknown))
   else
      (while (or (<= ?passbandAttenuation 0)
                 (<= ?stopbandAttenuation ?passbandAttenuation)
                 (<= ?stopbandEdge 0)
                 (<= ?passbandEdge ?stopbandEdge))
         (print "Values must satisfy 0 < Ap < As and 0 < fs < fp for a high-pass filter." crlf)
         (bind ?passbandAttenuation (askNumber "Maximum passband attenuation Ap (dB):"))
         (bind ?stopbandAttenuation (askNumber "Minimum stopband attenuation As (dB):"))
         (bind ?passbandEdge (askNumber "Passband edge frequency fp (Hz):"))
         (bind ?stopbandEdge (askNumber "Stopband edge frequency fs (Hz):"))
      ) ; while (or (<= ?passbandAttenuation 0) ...

      (assert (passbandAttenuation ?passbandAttenuation))
      (assert (stopbandAttenuation ?stopbandAttenuation))
      (assert (passbandEdge ?passbandEdge))
      (assert (stopbandEdge ?stopbandEdge))
   ) ; if (or (eq ?passbandAttenuation u) ...
) ; defrule askHighPassOrderSpecifications "collects high-pass values used to calculate filter order"

(defrule calculateLowPassOrder "derives the minimum low-pass order from Ap, As, fp, and fs"
   (explicit (lowPass y))
   (passbandAttenuation ?passbandAttenuation)
   (stopbandAttenuation ?stopbandAttenuation)
   (passbandEdge ?passbandEdge)
   (stopbandEdge ?stopbandEdge)
   (not (order ?))
=>
   (bind ?attenuationRatio
      (/ (- (** 10 (/ ?stopbandAttenuation ?*DECADE_SCALE*)) 1.0)
         (- (** 10 (/ ?passbandAttenuation ?*DECADE_SCALE*)) 1.0)))
   (bind ?frequencyRatio (/ ?stopbandEdge ?passbandEdge))
   (bind ?rawOrder
      (/ (log ?attenuationRatio)
         (* 2.0 (log ?frequencyRatio))))
   (bind ?minimumOrder (integer ?rawOrder))
   (if (< ?minimumOrder ?rawOrder) then
      (bind ?minimumOrder (+ ?minimumOrder 1))
   )
   (assert (order ?minimumOrder))
) ; defrule calculateLowPassOrder "derives the minimum low-pass order from Ap, As, fp, and fs"

(defrule calculateHighPassOrder "derives the minimum high-pass order from Ap, As, fp, and fs"
   (explicit (highPass y))
   (passbandAttenuation ?passbandAttenuation)
   (stopbandAttenuation ?stopbandAttenuation)
   (passbandEdge ?passbandEdge)
   (stopbandEdge ?stopbandEdge)
   (not (order ?))
=>
   (bind ?attenuationRatio
      (/ (- (** 10 (/ ?stopbandAttenuation ?*DECADE_SCALE*)) 1.0)
         (- (** 10 (/ ?passbandAttenuation ?*DECADE_SCALE*)) 1.0)))
   (bind ?frequencyRatio (/ ?passbandEdge ?stopbandEdge))
   (bind ?rawOrder
      (/ (log ?attenuationRatio)
         (* 2.0 (log ?frequencyRatio))))
   (bind ?minimumOrder (integer ?rawOrder))
   (if (< ?minimumOrder ?rawOrder) then
      (bind ?minimumOrder (+ ?minimumOrder 1))
   )
   (assert (order ?minimumOrder))
) ; defrule calculateHighPassOrder "derives the minimum high-pass order from Ap, As, fp, and fs"

/*
** Low-pass Butterworth cutoff from the passband edge:
** fc = fp / sqrt(10^(Ap/10) - 1). A low-pass yes selects this equation.
*/
(defrule needCutoffLowPass "derives the low-pass Butterworth cutoff from Ap and fp"
   (need-cutoff ?)
   (not (cutoff ?))
   (explicit (lowPass y))
   (passbandAttenuation ?passbandAttenuation)
   (passbandEdge ?passbandEdge)
=>
   (bind ?attenuationRatio (- (** 10 (/ ?passbandAttenuation ?*DECADE_SCALE*)) 1.0))
   (bind ?fc (/ ?passbandEdge (sqrt ?attenuationRatio)))
   (printline "Low-pass cutoff frequency from the passband specification: " ?fc " Hz")
   (assert (cutoff ?fc))
) ; defrule needCutoffLowPass "derives the low-pass Butterworth cutoff from Ap and fp"

/*
** High-pass Butterworth cutoff from the passband edge:
** fc = fp * sqrt(10^(Ap/10) - 1). A high-pass yes selects this equation.
*/
(defrule needCutoffHighPass "derives the high-pass Butterworth cutoff from Ap and fp"
   (need-cutoff ?)
   (not (cutoff ?))
   (explicit (highPass y))
   (passbandAttenuation ?passbandAttenuation)
   (passbandEdge ?passbandEdge)
=>
   (bind ?attenuationRatio (- (** 10 (/ ?passbandAttenuation ?*DECADE_SCALE*)) 1.0))
   (bind ?fc (* ?passbandEdge (sqrt ?attenuationRatio)))
   (printline "High-pass cutoff frequency from the passband specification: " ?fc " Hz")
   (assert (cutoff ?fc))
) ; defrule needCutoffHighPass "derives the high-pass Butterworth cutoff from Ap and fp"

/*
** Asks for fc when the user gave the order directly and no passband edge exists.
*/
(defrule needCutoffAsk "asks for the cutoff when no passband specification was given"
   (need-cutoff ?)
   (not (cutoff ?))
   (not (passbandEdge ?))
=>
   (bind ?fc (askNumber "Enter the cutoff frequency fc (Hz):"))
   (while (or (not (numberp ?fc)) (<= ?fc 0))
      (bind ?fc (askNumber "Enter a positive cutoff frequency fc (Hz):"))
   ) ; while (or (not (numberp ?fc)) (<= ?fc 0))
   (assert (cutoff ?fc))
) ; defrule needCutoffAsk "asks for the cutoff when no passband specification was given"

/*
** Asks whether the system should choose R and C. y opens the calculation
** rules. n is handled by a later rule that supplies the literal labels.
*/
(defrule needCalculateParts "asks whether to calculate resistor and capacitor values"
   (need-calculateParts ?)
   (not (calculateParts ?))
   (cutoff ?fc)
=>
   (bind ?answer (askYNU "Do you want the resistor and capacitor values calculated?"))
   (while (eq ?answer u)
      (bind ?answer (askYNU "Enter y or n. Do you want the resistor and capacitor values calculated?"))
   ) ; while (eq ?answer u)
   (assert (calculateParts ?answer))
) ; defrule needCalculateParts "asks whether to calculate resistor and capacitor values"

/*
** A recommendation needs a resistor. Ask once, after the user agrees to a
** calculation and the cutoff is known. Order is already known, so the prompt
** can name a first-order or second-order filter. A numeric answer is stored
** as r1. u is recorded in resistorChoice so the capacitor rules can run while
** the r1 goal stays open.
*/
(defrule needR1Ask "asks for a resistor once the cutoff is known"
   (need-r1 ?)
   (calculateParts y)
   (explicit (lowPass ?lowPass))
   (explicit (highPass ?highPass))
   (explicit (order ?order))
   (cutoff ?fc)
   (not (resistorChoice ?))
=>
   (if (and (numberp ?order) (= ?order 2)) then
      (if (eq ?lowPass y) then
         (printout t "low-pass, second-order filter." crlf)
      else
         (printout t "high-pass, second-order filter." crlf)
      )
   else
      (if (eq ?lowPass y) then
         (printout t "butterworth, low-pass, first-order filter." crlf)
      else
         (printout t "butterworth, high-pass, first-order filter." crlf)
      )
   ) ; if (and (numberp ?order) (= ?order 2))
   (printline "Choosing parts for a cutoff of " ?fc " Hz.")
   (bind ?resistance (askOptionalPositive
      "Enter a resistor value in ohms, or u if you do not have one:"))
   (if (numberp ?resistance) then
      (assert (r1 ?resistance))
      (assert (resistorChoice given))
   else
      (assert (resistorChoice unknown))
   )
) ; defrule needR1Ask "asks for a resistor once the cutoff is known"

/*
** A supplied resistor fixes the capacitor by fc = 1 / (2 * pi * R * C).
** The capacitor asserted as c1 is the nearest stocked E12 value. An ideal
** value outside the stocked decades ends the consultation.
*/
(defrule needC1FromResistor "derives the E12 capacitor from a supplied resistor and the cutoff"
   (need-c1 ?)
   (explicit (calculateParts y))
   (cutoff ?fc)
   (resistorChoice given)
   (r1 ?resistance)
=>
   (bind ?ideal (/ 1.0 (* 2.0 (pi) ?resistance ?fc)))
   (if (withinE12Range ?ideal ?*CAPACITOR_SCALES*) then
      (printline "Ideal capacitor: " (translateSIPrefix ?ideal "F"))
      (assert (c1 (nearestE12 ?ideal ?*CAPACITOR_SCALES*)))
   else
      (printline "No stocked E12 capacitor can realize that cutoff with this resistor.")
      (printline "Required capacitor: " (translateSIPrefix ?ideal "F"))
      (printline "Stocked range: " (translateSIPrefix (e12Limit min ?*CAPACITOR_SCALES*) "F")
         " to " (translateSIPrefix (e12Limit max ?*CAPACITOR_SCALES*) "F"))
   ) ; if (withinE12Range ?ideal ?*CAPACITOR_SCALES*)
) ; defrule needC1FromResistor "derives the E12 capacitor from a supplied resistor and the cutoff"

/*
** A supplied capacitor fixes the resistor by fc = 1 / (2 * pi * R * C).
** The resistor asserted as r1 is the nearest stocked E12 value.
*/
(defrule needR1FromCapacitor "derives the E12 resistor from a supplied capacitor and the cutoff"
   (need-r1 ?)
   (explicit (calculateParts y))
   (cutoff ?fc)
   (resistorChoice unknown)
   (capacitorChoice given)
   (c1 ?capacitance)
=>
   (bind ?ideal (/ 1.0 (* 2.0 (pi) ?capacitance ?fc)))
   (if (withinE12Range ?ideal ?*RESISTOR_SCALES*) then
      (printline "Ideal resistor: " (translateSIPrefix ?ideal "Ω"))
      (assert (r1 (nearestE12 ?ideal ?*RESISTOR_SCALES*)))
   else
      (printline "No stocked E12 resistor can realize that cutoff with this capacitor.")
      (printline "Required resistor: " (translateSIPrefix ?ideal "Ω"))
      (printline "Stocked range: " (translateSIPrefix (e12Limit min ?*RESISTOR_SCALES*) "Ω")
         " to " (translateSIPrefix (e12Limit max ?*RESISTOR_SCALES*) "Ω"))
   ) ; if (withinE12Range ?ideal ?*RESISTOR_SCALES*)
) ; defrule needR1FromCapacitor "derives the E12 resistor from a supplied capacitor and the cutoff"

/*
** Neither part was supplied. The r1 goal is still open. Ask for the cutoff
** error in percent, search the stocked E12 resistors and capacitors, and
** assert r1 and c1 together. No pair inside the tolerance ends the consultation.
*/
(defrule selectRcWhenBothUnknown "selects an E12 pair when neither part value was supplied"
   (need-r1 ?)
   (explicit (calculateParts y))
   (cutoff ?fc)
   (resistorChoice unknown)
   (capacitorChoice unknown)
=>
   (bind ?tolerance (askPositivePercent
      "Maximum cutoff-frequency error in percent (example: 5):"))
   (bind ?pair (selectStandardPair ?fc ?tolerance))
   (bind ?resistance (nth$ 1 ?pair))
   (bind ?capacitance (nth$ 2 ?pair))
   (if (numberp ?resistance) then
      (printline crlf "Closest E12 pair within the tolerance:")
      (assert (r1 ?resistance))
      (assert (c1 ?capacitance))
   else
      (printline "No E12 resistor and capacitor pair stays within "
         ?tolerance " percent of " ?fc " Hz.")
   ) ; if (numberp ?resistance)
) ; defrule selectRcWhenBothUnknown "selects an E12 pair when neither part value was supplied"


/*
** ==========================================================
** Here are the forward chained rules.
*/

/*
** Filter: high pass -> not low pass; etc.
*/
(defrule highPassFilters "filters for high-pass"
   (explicit (highPass y))
=>
   (assert (lowPass n) (bandPass n) (bandStop n))
)

(defrule lowPassFilters "filters for low-pass"
   (explicit (lowPass y))
=>
   (assert (highPass n) (bandPass n) (bandStop n))
)

(defrule bandPassFilters "filters for band-pass"
   (explicit (bandPass y))
=>
   (assert (highPass n) (lowPass n) (bandStop n))
)

(defrule bandStopFilters "filters for band-stop"
   (explicit (bandStop y))
=>
   (assert (highPass n) (lowPass n) (bandPass n))
)

/*
** The user declined calculated parts. Satisfy r1 and c1 with the literal
** names so the schematic can be labeled R1 = R1 and C1 = C1.
*/
(defrule useSymbolicRc "supplies literal R1 and C1 when calculation was declined"
   (explicit (calculateParts n))
   (need-r1 ?)
   (not (r1 ?))
=>
   (assert (r1 R1))
   (assert (c1 C1))
   (assert (resistorLabel "R1"))
   (assert (capacitorLabel "C1"))
) ; defrule useSymbolicRc "supplies literal R1 and C1 when calculation was declined"

(defrule labelCalculatedResistor "formats a calculated resistor for the schematic"
   (explicit (calculateParts y))
   (r1 ?resistance)
   (not (resistorLabel ?))
=>
   (if (numberp ?resistance) then
      (assert (resistorLabel (translateSIPrefix ?resistance "Ω")))
   )
) ; defrule labelCalculatedResistor "formats a calculated resistor for the schematic"

(defrule labelCalculatedCapacitor "formats a calculated capacitor for the schematic"
   (explicit (calculateParts y))
   (c1 ?capacitance)
   (not (capacitorLabel ?))
=>
   (if (numberp ?capacitance) then
      (assert (capacitorLabel (translateSIPrefix ?capacitance "F")))
   )
) ; defrule labelCalculatedCapacitor "formats a calculated capacitor for the schematic"

(defrule reportCalculatedPair "prints the cutoff produced by a calculated pair"
   (explicit (calculateParts y))
   (r1 ?resistance)
   (c1 ?capacitance)
   (cutoff ?fc)
   (not (partsReported))
=>
   (if (and (numberp ?resistance) (numberp ?capacitance)) then
      (reportRCPair ?resistance ?capacitance ?fc)
      (assert (partsReported))
   )
) ; defrule reportCalculatedPair "prints the cutoff produced by a calculated pair"


/*
** Asks for a capacitor only after the user left the resistor unknown.
** The r1 goal is still open, so Jess has not requested c1 yet. A numeric
** answer is stored as c1. u is recorded so the tolerance search can run.
*/
(defrule askC1WhenResistorUnknown "asks for a capacitor when the resistor was left unknown"
   (explicit (calculateParts y))
   (cutoff ?fc)
   (resistorChoice unknown)
   (not (capacitorChoice ?))
=>
   (if (> ?fc 0) then
      (bind ?capacitance (askOptionalPositive
         "Enter a capacitor value in farads, or u if you do not have one:"))
      (if (numberp ?capacitance) then
         (assert (c1 ?capacitance))
         (assert (capacitorChoice given))
      else
         (assert (capacitorChoice unknown))
      )
   else
   ) ; if (> ?fc 0)
) ; defrule askC1WhenResistorUnknown "asks for a capacitor when the resistor was left unknown"


/*
** Classifies a numeric gain so the recommendation rules do not compare a
** symbol. Unity is exactly 1. A larger gain uses the non-inverting stage.
** The explicit patterns are already known by the time a recommendation needs
** a gain, so this rule does not ask them. The gain goal stays closed until
** those patterns match.
*/
(defrule classifyGain "records whether the gain is unity or non-inverting"
   (or (explicit (lowPass y))
       (explicit (highPass y)))
   (explicit (approximationType butterworth))
   (explicit (order 1))
   (explicit (cutoff ?fc))
   (gain ?gain)
   (not (gainMode ?))
=>
   (if (and (numberp ?fc) (numberp ?gain) (= ?gain 1)) then
      (assert (gainMode unity))
   else
      (if (and (numberp ?fc) (numberp ?gain) (> ?gain 1)) then
         (assert (gainMode noninv))
      )
   ) ; if (and (numberp ?fc) (numberp ?gain) (= ?gain 1))
) ; defrule classifyGain "records whether the gain is unity or non-inverting"

/*
** This rule is triggered when the user doesn't know what the types of filter approximations are.
*/
(defrule approximationsAskIndirectly "asks indirectly for the filter approximation if the user can't answer directly"
   (tryApproximationsAgain)
=>
   (bind ?ans (askOptions "What matters most for how your filter handles different frequencies? 
   A. The frequencies that are kept should have as little variation in gain as possible.
   B. The filter should distinguish the frequencies I keep and reject as sharply as possible.
   C. The filter should preserve the signal's shape and timing as well as possible.
   D. I don't know.
  " (create$ a b c d)))

   (if (= ?ans a) then 
      (assert (approximationType butterworth))
   )
   (if (= ?ans b) then
      (assert (approximationType chebyshev))
   )
   (if (= ?ans c) then
      (assert (approximationType bessel))
   ) 
   (if (= ?ans d) then
      (assert (approximationType u)) ; unknown
   )
)

/*
** Second-order shape, continued after the direct question. One op-amp is the
** Sallen-Key stage. Two op-amps are the cascade, and they cost more.
*/
(defrule shapeAskByOpAmpCount "asks whether the second-order filter should use one or two op-amps"
   (tryShapeAgain)
   (not (shape ?))
   (explicit (order 2))
=>
   (bind ?ans (askOptions "A second-order filter can use one op-amp or two; two op-amps cost more but are simpler to adjust. Which do you want?
   A. One op-amp
   B. Two op-amps
   C. Not sure, or either is fine
  " (create$ a b c)))
   (if (= ?ans a) then
      (assert (shape sallenKey))
   )
   (if (= ?ans b) then
      (assert (shape cascading))
   )
   (if (= ?ans c) then
      (assert (tryShapeByFlatness))
   ) ; if (= ?ans c)
) ; defrule shapeAskByOpAmpCount "asks whether the second-order filter should use one or two op-amps"

/*
** Describes the Butterworth passband without naming it. The flat response is
** the Sallen-Key stage. The simpler schematic is the cascade.
*/
(defrule shapeAskByFlatness "asks whether the response should stay flat or the schematic should stay simple"
   (tryShapeByFlatness)
   (not (shape ?))
   (explicit (order 2))
=>
   (bind ?ans (askOptions "Which of these do you want?
   A. The passband stays flat, the gain is about 3 dB down at the cutoff, then the rolloff is steep
   B. A simpler schematic that is simpler to adjust, with a softer corner
   C. Not sure, or either is fine
  " (create$ a b c)))
   (if (= ?ans a) then
      (assert (shape sallenKey))
   )
   (if (= ?ans b) then
      (assert (shape cascading))
   )
   (if (= ?ans c) then
      (assert (tryShapeByQ))
   ) ; if (= ?ans c)
) ; defrule shapeAskByFlatness "asks whether the response should stay flat or the schematic should stay simple"

/*
** Last shape question. Q = 1/sqrt(2) is the Sallen-Key stage. Q <= 0.5 is the
** cascade. Another unknown answer closes the shape decision.
*/
(defrule shapeAskByQ "asks whether Q should be 1/sqrt(2) or at most 1/2"
   (tryShapeByQ)
   (not (shape ?))
   (explicit (order 2))
=>
   (bind ?ans (askOptions "Which Q do you want? Q is the quality factor
   A. Q = 1/sqrt(2)
   B. Q <= 0.5
   C. Not sure, or either is fine
  " (create$ a b c)))
   (if (= ?ans a) then
      (assert (shape sallenKey))
   )
   (if (= ?ans b) then
      (assert (shape cascading))
   )
   (if (= ?ans c) then
      (assert (shape u))
   ) ; if (= ?ans c)
) ; defrule shapeAskByQ "asks whether Q should be 1/sqrt(2) or at most 1/2"


/*
** ==================================================
** Here are the rules that will recommend the user a circuit diagram.
*/

/*
** Recommends the first-order Butterworth low-pass filter once backward
** chaining has asserted the cutoff, gain mode, and part labels.
*/
(defrule recommendUnityGainFirstOrderButterworthLowPass
      "recommends a unity gain first-order Butterworth low-pass recommendation"
   (lowPass y)
   (order 1)
   (approximationType butterworth)
   (cutoff ?fc)
   (gainMode unity)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?schematic (call CircuitGraphics drawFirstOrderButterworthLowPassUnityGain
         ?resistorLabel ?capacitorLabel))
      (showSchematic ?schematic (str-cat "First-order Butterworth low-pass filter, "
         ?fc " Hz"))
      (assert (done))
   )
) ; defrule recommendUnityGainFirstOrderButterworthLowPass

(defrule recommendNonInvFirstOrderButterworthLowPass "recommends a non-inverting
      first-order Butterworth low-pass recommendation"
   (lowPass y)
   (order 1)
   (approximationType butterworth)
   (cutoff ?fc)
   (gainMode noninv)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?schematic (call CircuitGraphics drawFirstOrderButterworthLowPassNonInv
         ?resistorLabel ?capacitorLabel "Rg" "Rf"))
      (showSchematic ?schematic (str-cat "First-order Butterworth non-inverting low-pass filter, "
         ?fc " Hz"))
      (assert (done))
   )
) ; defrule recommendNonInvFirstOrderButterworthLowPass

(defrule recommendUnityGainFirstOrderButterworthHighPass
      "recommends a unity gain first-order Butterworth high-pass recommendation"
   (highPass y)
   (order 1)
   (approximationType butterworth)
   (cutoff ?fc)
   (gainMode unity)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?schematic (call CircuitGraphics drawFirstOrderButterworthHighPassUnityGain
         ?resistorLabel ?capacitorLabel))
      (showSchematic ?schematic (str-cat "First-order Butterworth high-pass filter, "
         ?fc " Hz"))
      (assert (done))
   )
) ; defrule recommendUnityGainFirstOrderButterworthHighPass

(defrule recommendNonInvFirstOrderButterworthHighPass "recommends a non-inverting
      first-order Butterworth high-pass recommendation"
   (highPass y)
   (order 1)
   (approximationType butterworth)
   (cutoff ?fc)
   (gainMode noninv)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?schematic (call CircuitGraphics drawFirstOrderButterworthHighPassNonInv
         ?resistorLabel ?capacitorLabel "Rg" "Rf"))
      (showSchematic ?schematic (str-cat "First-order Butterworth non-inverting high-pass filter, "
         ?fc " Hz"))
      (assert (done))
   )
) ; defrule recommendNonInvFirstOrderButterworthHighPass

/*
** Second-order recommendations. The cutoff and one resistor/capacitor pair
** are already selected. Every part on the drawing uses that pair. A pair
** that is not numeric keeps the names R1, C1, R2, and C2. The window is
** shown, and then the consultation is finished.
*/
(defrule recommendCascadingSecondOrderLowPass
      "recommends a cascading second-order low-pass filter"
   (lowPass y)
   (order 2)
   (shape cascading)
   (cutoff ?fc)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?r1Label ?resistorLabel)
      (bind ?c1Label ?capacitorLabel)
      (bind ?r2Label ?resistorLabel)
      (bind ?c2Label ?capacitorLabel)
      (if (or (not (numberp ?resistance)) (not (numberp ?capacitance))) then
         (bind ?r1Label "R1")
         (bind ?c1Label "C1")
         (bind ?r2Label "R2")
         (bind ?c2Label "C2")
      ) ; if (or (not (numberp ?resistance)) (not (numberp ?capacitance)))
      (bind ?schematic (call CircuitGraphics drawSecondOrderButterworthLowPassCascade
         ?r1Label ?c1Label ?r2Label ?c2Label))
      (showSchematic ?schematic (str-cat
         "Second-order Butterworth low-pass filter (cascaded), " ?fc " Hz"))
      (assert (done))
   ) ; if (and (neq ?resistance nil) (neq ?capacitance nil))
) ; defrule recommendCascadingSecondOrderLowPass

(defrule recommendSallenKeySecondOrderLowPass
      "recommends a Sallen-Key second-order low-pass filter"
   (lowPass y)
   (order 2)
   (shape sallenKey)
   (cutoff ?fc)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?r1Label ?resistorLabel)
      (bind ?c1Label ?capacitorLabel)
      (bind ?r2Label ?resistorLabel)
      (bind ?c2Label ?capacitorLabel)
      (if (or (not (numberp ?resistance)) (not (numberp ?capacitance))) then
         (bind ?r1Label "R1")
         (bind ?c1Label "C1")
         (bind ?r2Label "R2")
         (bind ?c2Label "C2")
      ) ; if (or (not (numberp ?resistance)) (not (numberp ?capacitance)))
      (bind ?schematic (call CircuitGraphics drawSecondOrderButterworthLowPassSallenKey
         ?r1Label ?c1Label ?r2Label ?c2Label))
      (showSchematic ?schematic (str-cat
         "Second-order Butterworth low-pass filter (Sallen-Key), " ?fc " Hz"))
      (assert (done))
   ) ; if (and (neq ?resistance nil) (neq ?capacitance nil))
) ; defrule recommendSallenKeySecondOrderLowPass

(defrule recommendCascadingSecondOrderHighPass
      "recommends a cascading second-order high-pass filter"
   (highPass y)
   (order 2)
   (shape cascading)
   (cutoff ?fc)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?r1Label ?resistorLabel)
      (bind ?c1Label ?capacitorLabel)
      (bind ?r2Label ?resistorLabel)
      (bind ?c2Label ?capacitorLabel)
      (if (or (not (numberp ?resistance)) (not (numberp ?capacitance))) then
         (bind ?r1Label "R1")
         (bind ?c1Label "C1")
         (bind ?r2Label "R2")
         (bind ?c2Label "C2")
      ) ; if (or (not (numberp ?resistance)) (not (numberp ?capacitance)))
      (bind ?schematic (call CircuitGraphics drawSecondOrderButterworthHighPassCascade
         ?r1Label ?c1Label ?r2Label ?c2Label))
      (showSchematic ?schematic (str-cat
         "Second-order high-pass filter (cascaded), " ?fc " Hz"))
      (assert (done))
   ) ; if (and (neq ?resistance nil) (neq ?capacitance nil))
) ; defrule recommendCascadingSecondOrderHighPass

(defrule recommendSallenKeySecondOrderHighPass
      "recommends a Sallen-Key second-order high-pass filter"
   (highPass y)
   (order 2)
   (shape sallenKey)
   (cutoff ?fc)
   (r1 ?resistance)
   (c1 ?capacitance)
   (resistorLabel ?resistorLabel)
   (capacitorLabel ?capacitorLabel)
=>
   (if (and (neq ?resistance nil) (neq ?capacitance nil)) then
      (bind ?r1Label ?resistorLabel)
      (bind ?c1Label ?capacitorLabel)
      (bind ?r2Label ?resistorLabel)
      (bind ?c2Label ?capacitorLabel)
      (if (or (not (numberp ?resistance)) (not (numberp ?capacitance))) then
         (bind ?r1Label "R1")
         (bind ?c1Label "C1")
         (bind ?r2Label "R2")
         (bind ?c2Label "C2")
      ) ; if (or (not (numberp ?resistance)) (not (numberp ?capacitance)))
      (bind ?schematic (call CircuitGraphics drawSecondOrderButterworthHighPassSallenKey
         ?r1Label ?c1Label ?r2Label ?c2Label))
      (showSchematic ?schematic (str-cat
         "Second-order Butterworth high-pass filter (Sallen-Key), " ?fc " Hz"))
      (assert (done))
   ) ; if (and (neq ?resistance nil) (neq ?capacitance nil))
) ; defrule recommendSallenKeySecondOrderHighPass

/*
** These are the three supported band-stop topologies.
*/
(defrule recommendTwinT "recommends a twin-t notch band-stop filter"
   (bandStop y)
   (fewerThanThreeOpAmps y)
=>
   (print "The expert system does not support calculating RC values for this circuit, but the schematic is provided. " crlf)
   (bind ?schematic (call CircuitGraphics drawActiveTwinTNotch))
      (showSchematic ?schematic "Active Twin T Notch (Band-Stop Filter)")
      (assert (done))
)

(defrule recommendParallelLPFHPF "recommends a band-stop filter by parallel low and high pass filter"
   (bandStop y)
   (fewerThanThreeOpAmps n)
   (wideStopBand y)
=>
   (print "The expert system does not support calculating RC values for this circuit, but the schematic is provided. " crlf)
   (bind ?schematic (call CircuitGraphics drawParallelLowHighPassBandStop))
      (showSchematic ?schematic "Parallel LPF and HPF (Band-Stop Filter)")
      (assert (done))
)

(defrule recommendInputMinusBandpass "recommends a band-stop filter by input minus band-pass"
   (bandStop y)
   (fewerThanThreeOpAmps n)
   (wideStopBand n)
=>
   (print "The expert system does not support calculating RC values for this circuit, but the schematic is provided. " crlf)
   (bind ?schematic (call CircuitGraphics drawInputMinusBandPassBandStop))
      (showSchematic ?schematic "Input Minus Band-Pass (Band-Stop Filter)")
      (assert (done))
)

/*
** These are the supported bandpass filters.
*/
(defrule recommendCascadingBandPass "recommends a band-pass filter by cascading low- and high-pass filters"
   (bandPass y)
   (BPShape cascading)
=>
   (print "The expert system does not support calculating RC values for this circuit, but the schematic is provided. " crlf)
   (bind ?schematic (call CircuitGraphics drawBandPassHighPassLowPassCascade))
      (showSchematic ?schematic "Cascaded High-Pass and Low-Pass Filter (Band-Pass Filter)")
      (assert (done))
)

(defrule recommendSallenKeyBandPass "recommends a Sallen-key band-pass filter"
   (bandPass y)
   (BPShape sallenKey)
=>
   (print "The expert system does not support calculating RC values for this circuit, but the schematic is provided. " crlf)
   (bind ?schematic (call CircuitGraphics drawSallenKeyBandPass))
      (showSchematic ?schematic "Sallen-Key Band-Pass Filter")
      (assert (done))
)

/*
** These are the initial/ending rules for "I don't know" and the welcome message.
*/
(defrule initialDescription "Prints out a description and welcome statement"
   (declare (salience ?*INITIAL_SALIENCE*))
=>
   (print "Welcome to the Active Filter Expert System. This expert system will help you decide what active
filter to use and will recommend a high-level circuit schematic with resistor and capacitor values.

Please follow the instructions and answer the questions properly. Only the first character of your
token will be read, so inputting a 'yes' and a 'y' will produce the same result." crlf crlf crlf)
)

(defrule unsure "at the end, if the user doesn't know."
   (declare (salience ?*UNSURE_SALIENCE*))
   (not (done))
=>
   (print "I don't know what circuit to recommend to you. The circuit you have in mind may not be
supported by this expert system as of right now. Sorry!" crlf)
)
