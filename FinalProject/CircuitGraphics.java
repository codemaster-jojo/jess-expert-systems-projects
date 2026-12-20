/*
 * Jonny Tang, ChatGPT as a Co-Creator
 * November 19, 2026
 * 
 * ChatGPT assisted in creating this helper file. It created the helper methods to draw wires, etc.
 * and I prompted it for assistance on how to write the functions that actually draw the circuit
 * schematics, feeding it images from my interview notes.
 * 
 * This file provides Java2D helpers for drawing common circuit schematic symbols and wires.
 * The methods will be called in the expert system/JESS code to construct the circuit diagram.
 * 
 * Class CircuitGraphics contains these methods:
 * writeText         - Takes in position and text, displays it in the graphics object.
 * drawWire          - Draws a wire (line) from one point to another.
 * drawResistor      - Draws a resistor (zigzag) given a starting point and direction.
 * drawCapacitor     - Draws a capacitor (two parallel lines) given a starting point and direction.
 * drawOpAmp         - Draws an op-amp with + and - inputs and an output lead; either input can be on top.
 * prepareSchematic  - Fills a black canvas and selects white antialiased lines.
 * setDrawColor      - Selects the color used by later drawing calls.
 * setLabelFont      - Selects the font used by writeText.
 * drawNode          - Fills a connection dot centered on a point.
 * drawRoundedBorder - Draws a rounded rectangular border.
 * releaseGraphics   - Disposes a schematic drawing context.
 * drawFirstOrderButterworthLowPassUnityGain - Draws the unity-gain version.
 * drawFirstOrderButterworthLowPassNonInv - Draws the resistor-feedback version.
 * drawFirstOrderButterworthHighPassUnityGain - Draws the unity-gain high-pass version.
 * drawFirstOrderButterworthHighPassNonInv - Draws the non-inverting high-pass version.
 * drawSecondOrderButterworthLowPassCascade - Draws two unity-gain low-pass stages in series.
 * drawSecondOrderButterworthLowPassSallenKey - Draws the unity-gain Sallen-Key low-pass.
 * drawSecondOrderButterworthHighPassCascade - Draws two unity-gain high-pass stages in series.
 * drawSecondOrderButterworthHighPassSallenKey - Draws the unity-gain Sallen-Key high-pass.
 * drawActiveTwinTNotch - Draws the buffered twin-T notch with an output-fed reference node.
 * drawSallenKeyBandPass - Draws a Sallen-Key band-pass using its RC feedback network.
 * drawBandPassHighPassLowPassCascade - Draws buffered RC high-pass and low-pass stages in series.
 * drawParallelLowHighPassBandStop - Draws buffered low-pass and high-pass branches into an
 *                                   inverting summer.
 * drawInputMinusBandPassBandStop - Draws a buffered band-pass subtracted from the input.
 */

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

/**
 * Provides helpers for drawing circuit symbols with Java2D.
 * Coordinates and dimensions are measured in pixels.
 */
public final class CircuitGraphics
{
   private static final double HALF_TURN = 2.0;
   private static final double RESISTOR_LEAD_RATIO = 0.2;
   private static final double RESISTOR_HEIGHT_RATIO = 0.12;
   private static final double CAPACITOR_GAP_RATIO = 0.12;
   private static final double CAPACITOR_PLATE_RATIO = 0.2;
   private static final double OP_AMP_UPPER_INPUT_RATIO = 0.32;
   private static final double OP_AMP_LOWER_INPUT_RATIO = 0.68;

   private static final int RESISTOR_LENGTH = 60;
   private static final int CAPACITOR_LENGTH = 40;
   private static final int MIN_OP_AMP_DIMENSION = 20;
   private static final int RESISTOR_MAX_LEAD = 12;
   private static final int RESISTOR_MAX_HEIGHT = 6;
   private static final int RESISTOR_MIN_HEIGHT = 2;
   private static final int RESISTOR_MIN_TEETH = 2;
   private static final int RESISTOR_MAX_TEETH = 8;
   private static final int RESISTOR_PIXELS_PER_TOOTH = 7;
   private static final int CAPACITOR_MAX_GAP = 8;
   private static final int CAPACITOR_MIN_GAP = 4;
   private static final int CAPACITOR_MAX_PLATE = 12;
   private static final int CAPACITOR_MIN_PLATE = 5;
   private static final int OP_AMP_LEAD_LENGTH = 18;
   private static final int OP_AMP_MARK_HALF_WIDTH = 4;
   private static final int OP_AMP_MARK_CENTER_X = 10;
   private static final int OP_AMP_MARK_START_X = 6;
   private static final int OP_AMP_MARK_END_X = 14;
   private static final float SCHEMATIC_LINE_WIDTH = 2.0f;
   private static final int SCHEMATIC_FONT_SIZE = 15;
   private static final String SCHEMATIC_FONT_NAME = "SansSerif";

   private static final int FILTER_IMAGE_WIDTH = 1000;
   private static final int FILTER_UNITY_IMAGE_HEIGHT = 310;
   private static final int FILTER_NONINV_IMAGE_HEIGHT = 370;
   private static final int FILTER_TITLE_X = 24;
   private static final int FILTER_TITLE_Y = 34;
   private static final int FILTER_TITLE_SIZE = 16;
   private static final int FILTER_LABEL_SIZE = 15;
   private static final int FILTER_BORDER_X = 12;
   private static final int FILTER_BORDER_Y = 50;
   private static final int FILTER_BORDER_WIDTH = 976;
   private static final int FILTER_UNITY_BORDER_HEIGHT = 250;
   private static final int FILTER_NONINV_BORDER_HEIGHT = 310;
   private static final int FILTER_BORDER_ARC = 18;
   private static final int FILTER_SIGNAL_Y = 150;
   private static final int FILTER_VIN_TEXT_X = 28;
   private static final int FILTER_VIN_TEXT_Y = 155;
   private static final int FILTER_VIN_WIRE_X = 74;
   private static final int FILTER_RESISTOR_X = 104;
   private static final int FILTER_JUNCTION_X = 250;
   private static final int FILTER_OP_AMP_X = 390;
   private static final int FILTER_OP_AMP_WIDTH = 100;
   private static final int FILTER_OP_AMP_HEIGHT = 100;
   private static final int FILTER_OUTPUT_JUNCTION_X = 700;
   private static final int FILTER_VOUT_END_X = 880;
   private static final int FILTER_VOUT_TEXT_GAP = 12;
   private static final int FILTER_VOUT_TEXT_DY = 5;
   private static final int FILTER_LABEL_GAP = 32;
   private static final int FILTER_R_LABEL_DX = 18;
   private static final int FILTER_C_LABEL_GAP = 16;
   private static final int FILTER_C_LABEL_DY = 24;
   private static final int FILTER_GROUND_DROP = 36;
   private static final int FILTER_FEEDBACK_DROP = 10;
   private static final int FILTER_FEEDBACK_LABEL_DX = 210;
   private static final int FILTER_FEEDBACK_LABEL_DY = 18;
   private static final int FILTER_FOLLOWER_LABEL_DX = 150;
   private static final int FILTER_FOLLOWER_LABEL_DY = 26;
   private static final int FILTER_FEEDBACK_X = 650;
   private static final int FILTER_FEEDBACK_TOP_Y = 150;
   private static final int FILTER_FEEDBACK_MID_Y = 250;
   private static final int FILTER_FEEDBACK_BOTTOM_Y = 340;
   private static final int FILTER_FEEDBACK_GROUND_DROP = 36;
   private static final int FILTER_NODE_DIAMETER = 8;
   private static final int GROUND_TOP_HALF_WIDTH = 14;
   private static final int GROUND_MID_HALF_WIDTH = 9;
   private static final int GROUND_LOW_HALF_WIDTH = 4;
   private static final int GROUND_BAR_GAP = 6;
   private static final String FILTER_UNITY_GAIN_TITLE =
      "First-order Butterworth low-pass filter (unity-gain buffer):";
   private static final String FILTER_HIGH_PASS_UNITY_GAIN_TITLE =
      "First-order Butterworth high-pass filter (unity-gain buffer):";
   private static final String FILTER_NONINV_TITLE =
      "First-order Butterworth low-pass filter (non-inverting op-amp):";
   private static final String FILTER_HIGH_PASS_NONINV_TITLE =
      "First-order Butterworth high-pass filter (non-inverting op-amp):";
   private static final int CASCADE_IMAGE_WIDTH = 1240;
   private static final int CASCADE_BORDER_WIDTH = 1216;
   private static final int CASCADE_VIN_WIRE_X = 70;
   private static final int CASCADE_R1_X = 100;
   private static final int CASCADE_J1_X = 210;
   private static final int CASCADE_OP1_X = 300;
   private static final int CASCADE_OUT1_X = 470;
   private static final int CASCADE_LINK_X = 520;
   private static final int CASCADE_R2_X = 548;
   private static final int CASCADE_J2_X = 668;
   private static final int CASCADE_OP2_X = 760;
   private static final int CASCADE_OUT2_X = 940;
   private static final int CASCADE_VOUT_END_X = 1100;
   private static final String CASCADE_TITLE =
      "Second-order Butterworth low-pass filter (cascaded):";
   private static final String CASCADE_HIGH_PASS_TITLE =
      "Second-order high-pass filter (cascaded):";
   private static final int SALLEN_TOP_Y = 78;
   private static final int SALLEN_N1_X = 220;
   private static final int SALLEN_R2_X = 250;
   private static final int SALLEN_N2_X = 380;
   private static final int SALLEN_OP_AMP_X = 500;
   private static final String SALLEN_KEY_TITLE =
      "Second-order Butterworth low-pass filter (Sallen-Key):";
   private static final String SALLEN_KEY_HIGH_PASS_TITLE =
      "Second-order Butterworth high-pass filter (Sallen-Key):";

   private static final int BANDPASS_IMAGE_WIDTH = 1100;
   private static final int BANDPASS_IMAGE_HEIGHT = 430;
   private static final int BANDPASS_BORDER_WIDTH = 1076;
   private static final int BANDPASS_BORDER_HEIGHT = 370;
   private static final int BANDPASS_SIGNAL_Y = 170;
   private static final int BANDPASS_VIN_X = 70;
   private static final int BANDPASS_R1_X = 110;
   private static final int BANDPASS_NODE_A_X = 250;
   private static final int BANDPASS_C1_X = 280;
   private static final int BANDPASS_NODE_B_X = 410;
   private static final int BANDPASS_C2_X = 455;
   private static final int BANDPASS_R3_X = 530;
   private static final int BANDPASS_SALLEN_OP_AMP_X = 630;
   private static final int BANDPASS_OUTPUT_NODE_X = 850;
   private static final int BANDPASS_DIVIDER_X = 940;
   private static final int BANDPASS_R2_Y = 90;
   private static final int BANDPASS_R2_X = 310;
   private static final int BANDPASS_SHUNT_GROUND_Y = 266;
   private static final int BANDPASS_FEEDBACK_NODE_Y = 250;
   private static final int BANDPASS_RF_START_Y = 180;
   private static final int BANDPASS_RG_START_Y = 260;
   private static final int BANDPASS_GROUND_Y = 356;
   private static final String BANDPASS_SALLEN_TITLE =
      "Sallen-Key band-pass filter:";

   private static final int BANDPASS_CASCADE_IMAGE_WIDTH = 1240;
   private static final int BANDPASS_CASCADE_IMAGE_HEIGHT = 390;
   private static final int BANDPASS_CASCADE_BORDER_WIDTH = 1216;
   private static final int BANDPASS_CASCADE_BORDER_HEIGHT = 330;
   private static final int BANDPASS_CASCADE_SIGNAL_Y = 185;
   private static final int BANDPASS_CASCADE_VIN_X = 70;
   private static final int BANDPASS_CASCADE_C1_X = 120;
   private static final int BANDPASS_CASCADE_HP_NODE_X = 270;
   private static final int BANDPASS_CASCADE_HP_OP_AMP_X = 355;
   private static final int BANDPASS_CASCADE_HP_OUTPUT_X = 500;
   private static final int BANDPASS_CASCADE_R2_X = 540;
   private static final int BANDPASS_CASCADE_LP_NODE_X = 700;
   private static final int BANDPASS_CASCADE_LP_OP_AMP_X = 798;
   private static final int BANDPASS_CASCADE_LP_OUTPUT_X = 960;
   private static final int BANDPASS_CASCADE_VOUT_X = 1100;
   private static final int BANDPASS_CASCADE_FEEDBACK_Y = 66;
   private static final String BANDPASS_CASCADE_TITLE =
      "Band-pass filter (cascaded high-pass and low-pass stages):";

   private static final int WIRE_HOP_RADIUS = 6;
   private static final double WIRE_HOP_START_DEGREES = 180.0;
   private static final double WIRE_HOP_EXTENT_DEGREES = -180.0;
   private static final int OP_AMP_NAME_DX = 24;
   private static final int OP_AMP_NAME_DY = 5;

   private static final int TWIN_T_IMAGE_HEIGHT = 460;
   private static final int TWIN_T_BORDER_HEIGHT = 400;
   private static final int TWIN_T_LEFT_NODE_X = 130;
   private static final int TWIN_T_C1_X = 200;
   private static final int TWIN_T_MID_X = 340;
   private static final int TWIN_T_C2_X = 440;
   private static final int TWIN_T_RIGHT_NODE_X = 570;
   private static final int TWIN_T_REFERENCE_Y = 250;
   private static final int TWIN_T_BOTTOM_Y = 360;
   private static final int TWIN_T_GROUND_X = 180;
   private static final int TWIN_T_RQ2_X = 220;
   private static final int TWIN_T_RQ1_X = 410;
   private static final int TWIN_T_LEFT_R_X = 205;
   private static final int TWIN_T_RIGHT_R_X = 440;
   private static final int TWIN_T_OP_AMP_X = 680;
   private static final int TWIN_T_MINUS_TAP_X = 640;
   private static final int TWIN_T_OUTPUT_NODE_X = 860;
   private static final int TWIN_T_VOUT_END_X = 920;
   private static final int TWIN_T_NOTE_Y = 430;
   private static final int TWIN_T_Q_NOTE_X = 480;
   private static final String TWIN_T_TITLE = "Active twin-T notch filter:";
   private static final String TWIN_T_FREQUENCY_NOTE = "f0 = 1 / (2πRC)";
   private static final String TWIN_T_Q_NOTE = "For RQ1, RQ2 << R:  Q ≈ RQ2 / (4 RQ1)";

   private static final int PARALLEL_IMAGE_WIDTH = 1100;
   private static final int PARALLEL_BORDER_WIDTH = 1076;
   private static final int PARALLEL_IMAGE_HEIGHT = 560;
   private static final int PARALLEL_BORDER_HEIGHT = 500;
   private static final int PARALLEL_LOW_Y = 160;
   private static final int PARALLEL_HIGH_Y = 400;
   private static final int PARALLEL_VIN_Y = 280;
   private static final int PARALLEL_SPLIT_X = 100;
   private static final int PARALLEL_SERIES_X = 170;
   private static final int PARALLEL_JUNCTION_X = 310;
   private static final int PARALLEL_OP_AMP_X = 450;
   private static final int PARALLEL_FOLLOWER_X = 580;
   private static final int PARALLEL_RS_X = 660;
   private static final int PARALLEL_SUM_X = 780;
   private static final int PARALLEL_SUM_TOP_Y = 100;
   private static final int PARALLEL_FEEDBACK_RS_X = 860;
   private static final int PARALLEL_SUM_OP_AMP_X = 860;
   private static final int PARALLEL_SUM_OP_AMP_Y = 240;
   private static final int PARALLEL_PLUS_GROUND_X = 822;
   private static final int PARALLEL_OUTPUT_NODE_X = 1000;
   private static final int PARALLEL_VOUT_END_X = 1030;
   private static final int PARALLEL_BRANCH_LABEL_X = 150;
   private static final int PARALLEL_LOW_LABEL_Y = 100;
   private static final int PARALLEL_HIGH_LABEL_Y = 345;
   private static final String PARALLEL_TITLE =
      "Band-stop filter (parallel low-pass + high-pass, inverting summer):";

   private static final int SUBTRACT_IMAGE_WIDTH = 1100;
   private static final int SUBTRACT_BORDER_WIDTH = 1076;
   private static final int SUBTRACT_IMAGE_HEIGHT = 780;
   private static final int SUBTRACT_BORDER_HEIGHT = 720;
   private static final int SUBTRACT_TAP_X = 100;
   private static final int SUBTRACT_C_X = 150;
   private static final int SUBTRACT_HIGH_JUNCTION_X = 260;
   private static final int SUBTRACT_U1_X = 390;
   private static final int SUBTRACT_U1_OUTPUT_X = 530;
   private static final int SUBTRACT_LINK_X = 570;
   private static final int SUBTRACT_R_X = 600;
   private static final int SUBTRACT_LOW_JUNCTION_X = 700;
   private static final int SUBTRACT_U2_X = 860;
   private static final int SUBTRACT_DIVIDER_X = 820;
   private static final int SUBTRACT_DIVIDER_Y = 280;
   private static final int SUBTRACT_RG_X = 880;
   private static final int SUBTRACT_U2_OUTPUT_X = 1000;
   private static final int SUBTRACT_VBP_X = 1040;
   private static final int SUBTRACT_RETURN_X = 140;
   private static final int SUBTRACT_RETURN_Y = 420;
   private static final int SUBTRACT_RD_X = 260;
   private static final int SUBTRACT_MINUS_NODE_X = 470;
   private static final int SUBTRACT_PLUS_NODE_X = 400;
   private static final int SUBTRACT_PLUS_Y = 630;
   private static final int SUBTRACT_U3_X = 560;
   private static final int SUBTRACT_U3_Y = 520;
   private static final int SUBTRACT_FEEDBACK_Y = 490;
   private static final int SUBTRACT_FEEDBACK_RD_X = 590;
   private static final int SUBTRACT_OUTPUT_NODE_X = 740;
   private static final int SUBTRACT_VOUT_END_X = 800;
   private static final int SUBTRACT_V1_LABEL_DX = 8;
   private static final int SUBTRACT_V1_LABEL_RAISE = 12;
   private static final int SUBTRACT_VBP_LABEL_DX = 10;
   private static final int SUBTRACT_VBP_LABEL_Y = 340;
   private static final int SUBTRACT_GAIN_NOTE_X = 800;
   private static final int SUBTRACT_GAIN_NOTE_Y = 90;
   private static final int SUBTRACT_RC_NOTE_X = 150;
   private static final int SUBTRACT_RC_NOTE_Y = 340;
   private static final String SUBTRACT_TITLE =
      "Band-stop filter (input minus band-pass, difference amplifier):";
   private static final String SUBTRACT_GAIN_NOTE = "U2 closed-loop gain = 2";
   private static final String SUBTRACT_RC_NOTE =
      "Equal RC time constants; VBP / Vin = 1 at f0.";

   /**
    * Prevents instances of this static utility class.
    */
   private CircuitGraphics()
   {
   } // CircuitGraphics()

   /**
    * Describes the axis along which a component extends from its first
    * terminal (UP,DOWN,LEFT,RIGHT)
    */
   public enum Direction
   {
      RIGHT(0.0),
      DOWN(Math.PI / HALF_TURN),
      LEFT(Math.PI),
      UP(-Math.PI / HALF_TURN);

      private final double radians;

      /**
       * Stores the rotation used to draw in this direction.
       *
       * @param radians rotation from the positive horizontal axis
       */
      Direction(double radians)
      {
         this.radians = radians;
      } // Direction(double)
   } // Direction

   /**
    * Draws text with its baseline beginning at the supplied position.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal position of the text baseline
    * @param y vertical position of the text baseline
    * @param text text to draw; must not be null
    * @throws IllegalArgumentException if the drawing context or text is null
    */
   public static void writeText(Graphics2D g, int x, int y, String text)
   {
      if (g == null || text == null)
      {
         throw new IllegalArgumentException("Graphics and text are required");
      } // if (g == null || text == null)

      g.drawString(text, x, y);
   } // writeText(Graphics2D, int, int, String)

   /**
    * Draws a straight wire between two points.
    *
    * @param g destination drawing context; must not be null
    * @param x1 horizontal coordinate of the first endpoint
    * @param y1 vertical coordinate of the first endpoint
    * @param x2 horizontal coordinate of the second endpoint
    * @param y2 vertical coordinate of the second endpoint
    * @throws IllegalArgumentException if the drawing context is null
    */
   public static void drawWire(Graphics2D g, int x1, int y1, int x2, int y2)
   {
      requireGraphics(g);
      g.draw(new Line2D.Double(x1, y1, x2, y2));
   } // drawWire(Graphics2D, int, int, int, int)

   /**
    * Draws a fixed-length zig-zag resistor from a first terminal along the
    * given direction. The terminal-to-terminal length is RESISTOR_LENGTH.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal coordinate of the first terminal
    * @param y vertical coordinate of the first terminal
    * @param direction direction from the first terminal; must not be null
    * @throws IllegalArgumentException if the drawing context or direction is
    *         null
    */
   public static void drawResistor(Graphics2D g, int x, int y,
         Direction direction)
   {
      requireComponent(g, direction);

      Graphics2D componentGraphics = oriented(g, x, y, direction);
      try
      {
         double leadLength = Math.min(RESISTOR_MAX_LEAD,
            RESISTOR_LENGTH * RESISTOR_LEAD_RATIO);
         double bodyStart = leadLength;
         double bodyEnd = RESISTOR_LENGTH - leadLength;
         double amplitude = Math.min(RESISTOR_MAX_HEIGHT, Math.max(RESISTOR_MIN_HEIGHT,
            RESISTOR_LENGTH * RESISTOR_HEIGHT_RATIO));
         int teeth = Math.max(RESISTOR_MIN_TEETH, Math.min(RESISTOR_MAX_TEETH,
            (int) ((bodyEnd - bodyStart) / RESISTOR_PIXELS_PER_TOOTH)));

         componentGraphics.draw(new Line2D.Double(0.0, 0.0, bodyStart, 0.0));

         Path2D zigzag = new Path2D.Double();
         zigzag.moveTo(bodyStart, 0.0);
         for (int step = 1; step < teeth * 2; step++)
         {
            double pointX = bodyStart + (bodyEnd - bodyStart) * step
               / (teeth * 2.0);
            double pointY = step % 2 == 1 ? -amplitude : amplitude;
            zigzag.lineTo(pointX, pointY);
         } // for (int step = 1; step < teeth * 2; step++)
         zigzag.lineTo(bodyEnd, 0.0);

         componentGraphics.draw(zigzag);
         componentGraphics.draw(new Line2D.Double(bodyEnd, 0.0,
            RESISTOR_LENGTH, 0.0));
      } // try
      finally
      {
         componentGraphics.dispose();
      } // finally
   } // drawResistor(Graphics2D, int, int, Direction)

   /**
    * Draws a fixed-length two-plate capacitor from a first terminal along the
    * given direction. The terminal-to-terminal length is CAPACITOR_LENGTH.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal coordinate of the first terminal
    * @param y vertical coordinate of the first terminal
    * @param direction direction from the first terminal; must not be null
    * @throws IllegalArgumentException if the drawing context or direction is
    *         null
    */
   public static void drawCapacitor(Graphics2D g, int x, int y,
      Direction direction)
   {
      requireComponent(g, direction);

      Graphics2D componentGraphics = oriented(g, x, y, direction);
      try
      {
         double center = CAPACITOR_LENGTH / HALF_TURN;
         double gap = Math.min(CAPACITOR_MAX_GAP,
            Math.max(CAPACITOR_MIN_GAP, CAPACITOR_LENGTH * CAPACITOR_GAP_RATIO));
         double plateLength = Math.min(CAPACITOR_MAX_PLATE,
            Math.max(CAPACITOR_MIN_PLATE, CAPACITOR_LENGTH * CAPACITOR_PLATE_RATIO));

         componentGraphics.draw(new Line2D.Double(0.0, 0.0,
            center - gap / HALF_TURN, 0.0));
         componentGraphics.draw(new Line2D.Double(center + gap / HALF_TURN, 0.0, CAPACITOR_LENGTH, 0.0));
         componentGraphics.draw(new Line2D.Double(center - gap / HALF_TURN, 
            -plateLength, center - gap / HALF_TURN, plateLength));
         componentGraphics.draw(new Line2D.Double(center + gap / HALF_TURN,
            -plateLength, center + gap / HALF_TURN, plateLength));
      }
      finally
      {
         componentGraphics.dispose();
      } // finally
   } // drawCapacitor(Graphics2D, int, int, Direction)

   /**
    * Draws an op-amp with a triangular body, labeled inputs, and output lead.
    * The upper input is marked + and the lower input is marked -.
    * The position is the upper-left corner of the unrotated triangle bounds.
    * Width and height must each be at least MIN_OP_AMP_DIMENSION pixels.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal coordinate of the triangle's upper-left corner
    * @param y vertical coordinate of the triangle's upper-left corner
    * @param direction direction the triangle tip faces; must not be null
    * @param width width of the triangular body in pixels
    * @param height height of the triangular body in pixels
    * @throws IllegalArgumentException if an argument requirement is not met
    */
   public static void drawOpAmp(Graphics2D g, int x, int y,
      Direction direction, int width, int height)
   {
      drawOpAmp(g, x, y, direction, width, height, false);
   } // drawOpAmp(Graphics2D, int, int, Direction, int, int)

   /**
    * Draws an op-amp with a triangular body, labeled inputs, and output lead.
    * When invertingOnTop is true the upper input is marked - and the lower
    * input is marked +; otherwise the upper input is +. The position is the
    * upper-left corner of the unrotated triangle bounds. Width and height
    * must each be at least MIN_OP_AMP_DIMENSION pixels.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal coordinate of the triangle's upper-left corner
    * @param y vertical coordinate of the triangle's upper-left corner
    * @param direction direction the triangle tip faces; must not be null
    * @param width width of the triangular body in pixels
    * @param height height of the triangular body in pixels
    * @param invertingOnTop true to mark the upper input as the - input
    * @throws IllegalArgumentException if an argument requirement is not met
    */
   public static void drawOpAmp(Graphics2D g, int x, int y,
      Direction direction, int width, int height, boolean invertingOnTop)
   {
      requireGraphics(g);
      if (direction == null || width < MIN_OP_AMP_DIMENSION
         || height < MIN_OP_AMP_DIMENSION)
      {
         throw new IllegalArgumentException(
            "Direction is required and op-amp dimensions must be at least "
            + MIN_OP_AMP_DIMENSION);
      } // if (direction == null || width < MIN_OP_AMP_DIMENSION || height < MIN_OP_AMP_DIMENSION)

      Graphics2D componentGraphics = oriented(g, x, y, direction);
      try
      {
         double middle = height / HALF_TURN;
         Path2D triangle = new Path2D.Double();
         triangle.moveTo(0.0, 0.0);
         triangle.lineTo(0.0, height);
         triangle.lineTo(width, middle);
         triangle.closePath();
         componentGraphics.draw(triangle);

         double upperInputY = height * OP_AMP_UPPER_INPUT_RATIO;
         double lowerInputY = height * OP_AMP_LOWER_INPUT_RATIO;
         double inputX = -OP_AMP_LEAD_LENGTH;
         componentGraphics.draw(new Line2D.Double(inputX, upperInputY, 0.0, upperInputY));
         componentGraphics.draw(new Line2D.Double(inputX, lowerInputY, 0.0, lowerInputY));
         componentGraphics.draw(new Line2D.Double(width, middle, width + OP_AMP_LEAD_LENGTH, middle));

         double plusY = invertingOnTop ? lowerInputY : upperInputY;
         double minusY = invertingOnTop ? upperInputY : lowerInputY;
         componentGraphics.draw(new Line2D.Double(OP_AMP_MARK_START_X,
            plusY, OP_AMP_MARK_END_X, plusY));
         componentGraphics.draw(new Line2D.Double(OP_AMP_MARK_CENTER_X,
            plusY - OP_AMP_MARK_HALF_WIDTH, OP_AMP_MARK_CENTER_X,
            plusY + OP_AMP_MARK_HALF_WIDTH));
         componentGraphics.draw(new Line2D.Double(OP_AMP_MARK_START_X,
            minusY, OP_AMP_MARK_END_X, minusY));
      }
      finally
      {
         componentGraphics.dispose();
      } // finally
   } // drawOpAmp(Graphics2D, int, int, Direction, int, int, boolean)

   /**
    * Fills the image black, then selects white antialiased lines and the
    * default schematic font. Later calls can change the color and font.
    * Width and height must be positive and are the image size in pixels.
    *
    * @param g destination drawing context; must not be null
    * @param width image width in pixels; must be positive
    * @param height image height in pixels; must be positive
    * @throws IllegalArgumentException if the drawing context is null or the
    *         size is not positive
    */
   public static void prepareSchematic(Graphics2D g, int width, int height)
   {
      requireGraphics(g);
      if (width <= 0 || height <= 0)
      {
         throw new IllegalArgumentException(
            "Schematic width and height must be positive");
      } // if (width <= 0 || height <= 0)

      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
         RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
         RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      g.setColor(Color.BLACK);
      g.fillRect(0, 0, width, height);
      g.setColor(Color.WHITE);
      g.setStroke(new BasicStroke(SCHEMATIC_LINE_WIDTH));
      g.setFont(new Font(SCHEMATIC_FONT_NAME, Font.PLAIN, SCHEMATIC_FONT_SIZE));
   } // prepareSchematic(Graphics2D, int, int)

   /**
    * Selects the color used by later drawing calls.
    *
    * @param g destination drawing context; must not be null
    * @param color drawing color; must not be null
    * @throws IllegalArgumentException if the drawing context or color is null
    */
   public static void setDrawColor(Graphics2D g, Color color)
   {
      requireGraphics(g);
      if (color == null)
      {
         throw new IllegalArgumentException("Color is required");
      } // if (color == null)

      g.setColor(color);
   } // setDrawColor(Graphics2D, Color)

   /**
    * Selects the font used by writeText. Style is a Font style constant such
    * as Font.PLAIN or Font.BOLD. Size is the point size and must be positive.
    *
    * @param g destination drawing context; must not be null
    * @param style Font style constant; must not be negative
    * @param size point size; must be positive
    * @throws IllegalArgumentException if an argument requirement is not met
    */
   public static void setLabelFont(Graphics2D g, int style, int size)
   {
      requireGraphics(g);
      if (style < 0 || size <= 0)
      {
         throw new IllegalArgumentException(
            "Font style must be non-negative and size must be positive");
      } // if (style < 0 || size <= 0)

      g.setFont(new Font(SCHEMATIC_FONT_NAME, style, size));
   } // setLabelFont(Graphics2D, int, int)

   /**
    * Fills a connection dot centered on the supplied point. Diameter is the
    * dot size in pixels and must be positive.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal center of the dot
    * @param y vertical center of the dot
    * @param diameter dot diameter in pixels; must be positive
    * @throws IllegalArgumentException if the drawing context is null or the
    *         diameter is not positive
    */
   public static void drawNode(Graphics2D g, int x, int y, int diameter)
   {
      requireGraphics(g);
      if (diameter <= 0)
      {
         throw new IllegalArgumentException("Node diameter must be positive");
      } // if (diameter <= 0)

      int radius = diameter / 2;

      g.fillOval(x - radius, y - radius, diameter, diameter);
   } // drawNode(Graphics2D, int, int, int)

   /**
    * Draws a rounded rectangular border. Width, height, and arc must be
    * positive. The arc is used for both corner diameters.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal coordinate of the border's upper-left corner
    * @param y vertical coordinate of the border's upper-left corner
    * @param width border width in pixels; must be positive
    * @param height border height in pixels; must be positive
    * @param arc corner diameter in pixels; must be positive
    * @throws IllegalArgumentException if an argument requirement is not met
    */
   public static void drawRoundedBorder(Graphics2D g, int x, int y,
      int width, int height, int arc)
   {
      requireGraphics(g);
      if (width <= 0 || height <= 0 || arc <= 0)
      {
         throw new IllegalArgumentException(
            "Border width, height, and arc must be positive");
      } // if (width <= 0 || height <= 0 || arc <= 0)

      g.drawRoundRect(x, y, width, height, arc, arc);
   } // drawRoundedBorder(Graphics2D, int, int, int, int, int)

   /**
    * Disposes a drawing context created for a schematic. The context must not
    * be used after this call.
    *
    * @param g drawing context to dispose; must not be null
    * @throws IllegalArgumentException if the drawing context is null
    */
   public static void releaseGraphics(Graphics2D g)
   {
      requireGraphics(g);
      g.dispose();
   } // releaseGraphics(Graphics2D)

   /**
    * Draws the three horizontal bars of a ground symbol. The caller draws the
    * stem that ends at (x, y). The longest bar is centered on that point and
    * the shorter bars are stacked below it.
    *
    * @param g destination drawing context; must not be null
    * @param x horizontal center of the ground bars
    * @param y vertical position of the longest bar
    */
   private static void drawGround(Graphics2D g, int x, int y)
   {
      int middleBarY = y + GROUND_BAR_GAP;
      int lowBarY = middleBarY + GROUND_BAR_GAP;

      drawWire(g, x - GROUND_TOP_HALF_WIDTH, y, x + GROUND_TOP_HALF_WIDTH, y);
      drawWire(g, x - GROUND_MID_HALF_WIDTH, middleBarY,
         x + GROUND_MID_HALF_WIDTH, middleBarY);
      drawWire(g, x - GROUND_LOW_HALF_WIDTH, lowBarY,
         x + GROUND_LOW_HALF_WIDTH, lowBarY);
   } // drawGround(Graphics2D, int, int)

   /**
    * Draws a horizontal wire from startX to endX that hops over a vertical
    * wire at hopX without connecting to it. startX must be less than
    * hopX - WIRE_HOP_RADIUS, and hopX + WIRE_HOP_RADIUS must be less than endX.
    *
    * @param g destination drawing context; must not be null
    * @param startX horizontal coordinate of the left end
    * @param endX horizontal coordinate of the right end
    * @param y vertical coordinate of the wire
    * @param hopX horizontal coordinate of the crossed vertical wire
    */
   private static void drawHoppingWire(Graphics2D g, int startX, int endX, int y,
      int hopX)
   {
      drawWire(g, startX, y, hopX - WIRE_HOP_RADIUS, y);
      g.draw(new Arc2D.Double(hopX - WIRE_HOP_RADIUS, y - WIRE_HOP_RADIUS,
         WIRE_HOP_RADIUS * HALF_TURN, WIRE_HOP_RADIUS * HALF_TURN,
         WIRE_HOP_START_DEGREES, WIRE_HOP_EXTENT_DEGREES, Arc2D.OPEN));
      drawWire(g, hopX + WIRE_HOP_RADIUS, y, endX, y);
   } // drawHoppingWire(Graphics2D, int, int, int, int)

   /**
    * Draws a first-order Butterworth low-pass filter: a series resistor, a
    * capacitor from the RC junction to ground, and an op-amp voltage follower.
    * The resistor and capacitor labels are drawn beside those parts.
    *
    * @param resistorLabel text drawn at the resistor, such as "R1 = 3.3kΩ";
    *        must not be null
    * @param capacitorLabel text drawn at the capacitor, such as "C1 = 47nF";
    *        must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if either label is null
    */
   public static BufferedImage drawFirstOrderButterworthLowPassUnityGain(
      String resistorLabel, String capacitorLabel)
   {
      if (resistorLabel == null || capacitorLabel == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (resistorLabel == null || capacitorLabel == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plusLeadX = FILTER_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = FILTER_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int resistorEnd = FILTER_RESISTOR_X + RESISTOR_LENGTH;
      int capacitorEndY = FILTER_SIGNAL_Y + CAPACITOR_LENGTH;
      int groundY = capacitorEndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, FILTER_UNITY_GAIN_TITLE);

         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, resistorEnd, FILTER_SIGNAL_Y,
            FILTER_JUNCTION_X, FILTER_SIGNAL_Y);
         drawWire(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y,
            plusLeadX, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, FILTER_JUNCTION_X, capacitorEndY,
            FILTER_JUNCTION_X, groundY);
         drawGround(graphics, FILTER_JUNCTION_X, groundY);
         drawOpAmp(graphics, FILTER_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, outputY,
            FILTER_OUTPUT_JUNCTION_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, feedbackY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, feedbackY,
            plusLeadX, feedbackY);
         drawWire(graphics, plusLeadX, feedbackY, plusLeadX, minusY);
         drawNode(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R1 = " + resistorLabel);
         writeText(graphics, FILTER_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C1 = " + capacitorLabel);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
         writeText(graphics, plusLeadX + FILTER_FEEDBACK_LABEL_DX,
            feedbackY - FILTER_FEEDBACK_LABEL_DY, "Feedback");
         writeText(graphics, plusLeadX + FILTER_FOLLOWER_LABEL_DX,
            feedbackY + FILTER_FOLLOWER_LABEL_DY, "Op-amp voltage follower");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawFirstOrderButterworthLowPassUnityGain(String, String)

   /**
    * Draws a first-order Butterworth high-pass filter: a series capacitor, a
    * resistor from the RC junction to ground, and an op-amp voltage follower.
    * The resistor and capacitor labels are drawn beside those parts.
    *
    * @param resistorLabel text drawn at the resistor, such as "3.3kΩ";
    *        must not be null
    * @param capacitorLabel text drawn at the capacitor, such as "47nF";
    *        must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if either label is null
    */
   public static BufferedImage drawFirstOrderButterworthHighPassUnityGain(
      String resistorLabel, String capacitorLabel)
   {
      if (resistorLabel == null || capacitorLabel == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (resistorLabel == null || capacitorLabel == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plusLeadX = FILTER_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = FILTER_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int capacitorEnd = FILTER_RESISTOR_X + CAPACITOR_LENGTH;
      int resistorEndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
      int groundY = resistorEndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, FILTER_HIGH_PASS_UNITY_GAIN_TITLE);

         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, capacitorEnd, FILTER_SIGNAL_Y,
            FILTER_JUNCTION_X, FILTER_SIGNAL_Y);
         drawWire(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y,
            plusLeadX, FILTER_SIGNAL_Y);
         drawResistor(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, FILTER_JUNCTION_X, resistorEndY,
            FILTER_JUNCTION_X, groundY);
         drawGround(graphics, FILTER_JUNCTION_X, groundY);
         drawOpAmp(graphics, FILTER_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, outputY,
            FILTER_OUTPUT_JUNCTION_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, feedbackY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, feedbackY,
            plusLeadX, feedbackY);
         drawWire(graphics, plusLeadX, feedbackY, plusLeadX, minusY);
         drawNode(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C1 = " + capacitorLabel);
         writeText(graphics, FILTER_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "R1 = " + resistorLabel);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
         writeText(graphics, plusLeadX + FILTER_FEEDBACK_LABEL_DX,
            feedbackY - FILTER_FEEDBACK_LABEL_DY, "Feedback");
         writeText(graphics, plusLeadX + FILTER_FOLLOWER_LABEL_DX,
            feedbackY + FILTER_FOLLOWER_LABEL_DY, "Op-amp voltage follower");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawFirstOrderButterworthHighPassUnityGain(String, String)

   /**
    * Draws the RC low-pass followed by a non-inverting op-amp. Rf connects
    * output to the inverting-input divider node; Rg connects that node to
    * ground. All labels are required.
    */
   public static BufferedImage drawFirstOrderButterworthLowPassNonInv(
      String resistorLabel, String capacitorLabel,
      String rgLabel, String rfLabel)
   {
      if (resistorLabel == null || capacitorLabel == null
         || rgLabel == null || rfLabel == null)
      {
         throw new IllegalArgumentException("All resistor and capacitor labels are required");
      } // if labels are null

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_NONINV_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_NONINV_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, FILTER_NONINV_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_NONINV_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
         int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
         int opAmpY = FILTER_SIGNAL_Y - lowerOffset;
         int plusY = opAmpY + lowerOffset;
         int minusY = opAmpY + upperOffset;
         int outputY = opAmpY + (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
         int plusX = FILTER_OP_AMP_X - OP_AMP_LEAD_LENGTH;
         int outputX = FILTER_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
         int resistorEnd = FILTER_RESISTOR_X + RESISTOR_LENGTH;
         int capacitorEndY = FILTER_SIGNAL_Y + CAPACITOR_LENGTH;
         int capacitorGroundY = capacitorEndY + FILTER_GROUND_DROP;
         int feedbackX = FILTER_FEEDBACK_X;
         int rfStartY = outputY + 20;
         int dividerY = rfStartY + RESISTOR_LENGTH + 20;
         int rgStartY = dividerY + 10;
         int rgEndY = rgStartY + RESISTOR_LENGTH;

         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, resistorEnd, FILTER_SIGNAL_Y, FILTER_JUNCTION_X, FILTER_SIGNAL_Y);
         drawWire(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, plusX, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, FILTER_JUNCTION_X, capacitorEndY, FILTER_JUNCTION_X, capacitorGroundY);
         drawGround(graphics, FILTER_JUNCTION_X, capacitorGroundY);
         drawOpAmp(graphics, FILTER_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputX, outputY, FILTER_VOUT_END_X, outputY);

         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, rfStartY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            feedbackX, outputY);
         drawWire(graphics, feedbackX, outputY, feedbackX, rfStartY);
         drawResistor(graphics, feedbackX, rfStartY, Direction.DOWN);
         drawWire(graphics, feedbackX, rfStartY + RESISTOR_LENGTH,
            feedbackX, dividerY);
         drawNode(graphics, feedbackX, dividerY, FILTER_NODE_DIAMETER);
         drawWire(graphics, feedbackX, dividerY, feedbackX, rgStartY);
         drawResistor(graphics, feedbackX, rgStartY, Direction.DOWN);
         drawWire(graphics, feedbackX, rgEndY, feedbackX, rgEndY + FILTER_GROUND_DROP);
         drawGround(graphics, feedbackX, rgEndY + FILTER_GROUND_DROP);
         drawWire(graphics, feedbackX, dividerY, plusX - 30, dividerY);
         drawWire(graphics, plusX - 30, dividerY, plusX - 30, minusY);
         drawWire(graphics, plusX - 30, minusY, plusX, minusY);
         drawNode(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R1 = " + resistorLabel);
         writeText(graphics, FILTER_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C1 = " + capacitorLabel);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
         writeText(graphics, feedbackX + 15, rfStartY + RESISTOR_LENGTH / 2, "Rf = " + rfLabel);
         writeText(graphics, feedbackX + 15, rgStartY + RESISTOR_LENGTH / 2, "Rg = " + rgLabel);
      }
      finally
      {
         graphics.dispose();
      } // finally
      return image;
   } // drawFirstOrderButterworthLowPassNonInv(String, String, String, String)

   /**
    * Draws the RC high-pass followed by a non-inverting op-amp. The capacitor
    * is in series and the resistor shunts the junction to ground. Rf connects
    * the output to the inverting-input divider node; Rg connects that node to
    * ground. All labels are required.
    *
    * @param resistorLabel text drawn at the shunt resistor; must not be null
    * @param capacitorLabel text drawn at the series capacitor; must not be null
    * @param rgLabel text drawn at Rg; must not be null
    * @param rfLabel text drawn at Rf; must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if any label is null
    */
   public static BufferedImage drawFirstOrderButterworthHighPassNonInv(
      String resistorLabel, String capacitorLabel,
      String rgLabel, String rfLabel)
   {
      if (resistorLabel == null || capacitorLabel == null
         || rgLabel == null || rfLabel == null)
      {
         throw new IllegalArgumentException("All resistor and capacitor labels are required");
      } // if labels are null

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_NONINV_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_NONINV_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, FILTER_HIGH_PASS_NONINV_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_NONINV_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
         int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
         int opAmpY = FILTER_SIGNAL_Y - lowerOffset;
         int minusY = opAmpY + upperOffset;
         int outputY = opAmpY + (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
         int plusX = FILTER_OP_AMP_X - OP_AMP_LEAD_LENGTH;
         int outputX = FILTER_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
         int capacitorEnd = FILTER_RESISTOR_X + CAPACITOR_LENGTH;
         int resistorEndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
         int resistorGroundY = resistorEndY + FILTER_GROUND_DROP;
         int feedbackX = FILTER_FEEDBACK_X;
         int rfStartY = outputY + 20;
         int dividerY = rfStartY + RESISTOR_LENGTH + 20;
         int rgStartY = dividerY + 10;
         int rgEndY = rgStartY + RESISTOR_LENGTH;

         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, capacitorEnd, FILTER_SIGNAL_Y, FILTER_JUNCTION_X, FILTER_SIGNAL_Y);
         drawWire(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, plusX, FILTER_SIGNAL_Y);
         drawResistor(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, FILTER_JUNCTION_X, resistorEndY, FILTER_JUNCTION_X, resistorGroundY);
         drawGround(graphics, FILTER_JUNCTION_X, resistorGroundY);
         drawOpAmp(graphics, FILTER_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputX, outputY, FILTER_VOUT_END_X, outputY);

         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, rfStartY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            feedbackX, outputY);
         drawWire(graphics, feedbackX, outputY, feedbackX, rfStartY);
         drawResistor(graphics, feedbackX, rfStartY, Direction.DOWN);
         drawWire(graphics, feedbackX, rfStartY + RESISTOR_LENGTH,
            feedbackX, dividerY);
         drawNode(graphics, feedbackX, dividerY, FILTER_NODE_DIAMETER);
         drawWire(graphics, feedbackX, dividerY, feedbackX, rgStartY);
         drawResistor(graphics, feedbackX, rgStartY, Direction.DOWN);
         drawWire(graphics, feedbackX, rgEndY, feedbackX, rgEndY + FILTER_GROUND_DROP);
         drawGround(graphics, feedbackX, rgEndY + FILTER_GROUND_DROP);
         drawWire(graphics, feedbackX, dividerY, plusX - 30, dividerY);
         drawWire(graphics, plusX - 30, dividerY, plusX - 30, minusY);
         drawWire(graphics, plusX - 30, minusY, plusX, minusY);
         drawNode(graphics, FILTER_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C1 = " + capacitorLabel);
         writeText(graphics, FILTER_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "R1 = " + resistorLabel);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
         writeText(graphics, feedbackX + 15, rfStartY + RESISTOR_LENGTH / 2, "Rf = " + rfLabel);
         writeText(graphics, feedbackX + 15, rgStartY + RESISTOR_LENGTH / 2, "Rg = " + rgLabel);
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawFirstOrderButterworthHighPassNonInv(String, String, String, String)

   /**
    * Draws a second-order low-pass as two first-order unity-gain stages in
    * series. Each stage is a series resistor, a capacitor to ground, and a
    * voltage follower. The first follower output steps up into the second
    * resistor.
    *
    * @param r1Label text drawn at the first resistor; must not be null
    * @param c1Label text drawn at the first capacitor; must not be null
    * @param r2Label text drawn at the second resistor; must not be null
    * @param c2Label text drawn at the second capacitor; must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if any label is null
    */
   public static BufferedImage drawSecondOrderButterworthLowPassCascade(
      String r1Label, String c1Label, String r2Label, String c2Label)
   {
      if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plus1X = CASCADE_OP1_X - OP_AMP_LEAD_LENGTH;
      int plus2X = CASCADE_OP2_X - OP_AMP_LEAD_LENGTH;
      int outputLead1X = CASCADE_OP1_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int outputLead2X = CASCADE_OP2_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int r1End = CASCADE_R1_X + RESISTOR_LENGTH;
      int r2End = CASCADE_R2_X + RESISTOR_LENGTH;
      int capacitorEndY = FILTER_SIGNAL_Y + CAPACITOR_LENGTH;
      int groundY = capacitorEndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(CASCADE_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, CASCADE_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, CASCADE_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            CASCADE_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, CASCADE_VIN_WIRE_X, FILTER_SIGNAL_Y,
            CASCADE_R1_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, CASCADE_R1_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, r1End, FILTER_SIGNAL_Y, CASCADE_J1_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, plus1X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, CASCADE_J1_X, capacitorEndY, CASCADE_J1_X, groundY);
         drawGround(graphics, CASCADE_J1_X, groundY);
         drawOpAmp(graphics, CASCADE_OP1_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLead1X, outputY, CASCADE_OUT1_X, outputY);
         drawWire(graphics, CASCADE_OUT1_X, outputY, CASCADE_OUT1_X, feedbackY);
         drawWire(graphics, CASCADE_OUT1_X, feedbackY, plus1X, feedbackY);
         drawWire(graphics, plus1X, feedbackY, plus1X, minusY);
         drawWire(graphics, CASCADE_OUT1_X, outputY, CASCADE_LINK_X, outputY);
         drawWire(graphics, CASCADE_LINK_X, outputY, CASCADE_LINK_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_LINK_X, FILTER_SIGNAL_Y, CASCADE_R2_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, CASCADE_R2_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, r2End, FILTER_SIGNAL_Y, CASCADE_J2_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, plus2X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, CASCADE_J2_X, capacitorEndY, CASCADE_J2_X, groundY);
         drawGround(graphics, CASCADE_J2_X, groundY);
         drawOpAmp(graphics, CASCADE_OP2_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLead2X, outputY, CASCADE_OUT2_X, outputY);
         drawWire(graphics, CASCADE_OUT2_X, outputY, CASCADE_VOUT_END_X, outputY);
         drawWire(graphics, CASCADE_OUT2_X, outputY, CASCADE_OUT2_X, feedbackY);
         drawWire(graphics, CASCADE_OUT2_X, feedbackY, plus2X, feedbackY);
         drawWire(graphics, plus2X, feedbackY, plus2X, minusY);
         drawNode(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_OUT1_X, outputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_OUT2_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, CASCADE_R1_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R1 = " + r1Label);
         writeText(graphics, CASCADE_J1_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C1 = " + c1Label);
         writeText(graphics, CASCADE_R2_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R2 = " + r2Label);
         writeText(graphics, CASCADE_J2_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C2 = " + c2Label);
         writeText(graphics, CASCADE_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawSecondOrderButterworthLowPassCascade(String, String, String, String)

   /**
    * Draws a unity-gain Sallen-Key second-order low-pass. R1 and R2 are in
    * series into the positive input, C2 shunts that input to ground, and C1
    * runs above the op-amp from the R1-R2 junction back to the output node.
    * The output wire continues past that node to Vout.
    *
    * @param r1Label text drawn at the first series resistor; must not be null
    * @param c1Label text drawn at the feedback capacitor; must not be null
    * @param r2Label text drawn at the second series resistor; must not be null
    * @param c2Label text drawn at the shunt capacitor; must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if any label is null
    */
   public static BufferedImage drawSecondOrderButterworthLowPassSallenKey(
      String r1Label, String c1Label, String r2Label, String c2Label)
   {
      if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plusX = SALLEN_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = SALLEN_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int r1End = FILTER_RESISTOR_X + RESISTOR_LENGTH;
      int r2End = SALLEN_R2_X + RESISTOR_LENGTH;
      int c1Top = FILTER_SIGNAL_Y - CAPACITOR_LENGTH;
      int c2EndY = FILTER_SIGNAL_Y + CAPACITOR_LENGTH;
      int groundY = c2EndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, SALLEN_KEY_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, r1End, FILTER_SIGNAL_Y, SALLEN_N1_X, FILTER_SIGNAL_Y);
         drawWire(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, SALLEN_R2_X, FILTER_SIGNAL_Y);
         drawResistor(graphics, SALLEN_R2_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, r2End, FILTER_SIGNAL_Y, SALLEN_N2_X, FILTER_SIGNAL_Y);
         drawWire(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, plusX, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, SALLEN_N2_X, c2EndY, SALLEN_N2_X, groundY);
         drawGround(graphics, SALLEN_N2_X, groundY);
         drawCapacitor(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, Direction.UP);
         drawWire(graphics, SALLEN_N1_X, c1Top, SALLEN_N1_X, SALLEN_TOP_Y);
         drawWire(graphics, SALLEN_N1_X, SALLEN_TOP_Y,
            FILTER_OUTPUT_JUNCTION_X, SALLEN_TOP_Y);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, SALLEN_TOP_Y,
            FILTER_OUTPUT_JUNCTION_X, outputY);
         drawOpAmp(graphics, SALLEN_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, outputY, FILTER_OUTPUT_JUNCTION_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, feedbackY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, feedbackY, plusX, feedbackY);
         drawWire(graphics, plusX, feedbackY, plusX, minusY);
         drawNode(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R1 = " + r1Label);
         writeText(graphics, SALLEN_R2_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R2 = " + r2Label);
         writeText(graphics, SALLEN_N1_X + FILTER_C_LABEL_GAP,
            SALLEN_TOP_Y - FILTER_C_LABEL_GAP, "C1 = " + c1Label);
         writeText(graphics, SALLEN_N2_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C2 = " + c2Label);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawSecondOrderButterworthLowPassSallenKey(String, String, String, String)

   /**
    * Draws a second-order high-pass as two first-order unity-gain stages in
    * series. Each stage is a series capacitor, a resistor to ground, and a
    * voltage follower. The first follower output steps up into the second
    * capacitor.
    *
    * @param r1Label text drawn at the first shunt resistor; must not be null
    * @param c1Label text drawn at the first series capacitor; must not be null
    * @param r2Label text drawn at the second shunt resistor; must not be null
    * @param c2Label text drawn at the second series capacitor; must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if any label is null
    */
   public static BufferedImage drawSecondOrderButterworthHighPassCascade(
      String r1Label, String c1Label, String r2Label, String c2Label)
   {
      if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plus1X = CASCADE_OP1_X - OP_AMP_LEAD_LENGTH;
      int plus2X = CASCADE_OP2_X - OP_AMP_LEAD_LENGTH;
      int outputLead1X = CASCADE_OP1_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int outputLead2X = CASCADE_OP2_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int c1End = CASCADE_R1_X + CAPACITOR_LENGTH;
      int c2End = CASCADE_R2_X + CAPACITOR_LENGTH;
      int resistorEndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
      int groundY = resistorEndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(CASCADE_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, CASCADE_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, CASCADE_HIGH_PASS_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            CASCADE_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, CASCADE_VIN_WIRE_X, FILTER_SIGNAL_Y,
            CASCADE_R1_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, CASCADE_R1_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c1End, FILTER_SIGNAL_Y, CASCADE_J1_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, plus1X, FILTER_SIGNAL_Y);
         drawResistor(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, CASCADE_J1_X, resistorEndY, CASCADE_J1_X, groundY);
         drawGround(graphics, CASCADE_J1_X, groundY);
         drawOpAmp(graphics, CASCADE_OP1_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLead1X, outputY, CASCADE_OUT1_X, outputY);
         drawWire(graphics, CASCADE_OUT1_X, outputY, CASCADE_OUT1_X, feedbackY);
         drawWire(graphics, CASCADE_OUT1_X, feedbackY, plus1X, feedbackY);
         drawWire(graphics, plus1X, feedbackY, plus1X, minusY);
         drawWire(graphics, CASCADE_OUT1_X, outputY, CASCADE_LINK_X, outputY);
         drawWire(graphics, CASCADE_LINK_X, outputY, CASCADE_LINK_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_LINK_X, FILTER_SIGNAL_Y, CASCADE_R2_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, CASCADE_R2_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c2End, FILTER_SIGNAL_Y, CASCADE_J2_X, FILTER_SIGNAL_Y);
         drawWire(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, plus2X, FILTER_SIGNAL_Y);
         drawResistor(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, CASCADE_J2_X, resistorEndY, CASCADE_J2_X, groundY);
         drawGround(graphics, CASCADE_J2_X, groundY);
         drawOpAmp(graphics, CASCADE_OP2_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLead2X, outputY, CASCADE_OUT2_X, outputY);
         drawWire(graphics, CASCADE_OUT2_X, outputY, CASCADE_VOUT_END_X, outputY);
         drawWire(graphics, CASCADE_OUT2_X, outputY, CASCADE_OUT2_X, feedbackY);
         drawWire(graphics, CASCADE_OUT2_X, feedbackY, plus2X, feedbackY);
         drawWire(graphics, plus2X, feedbackY, plus2X, minusY);
         drawNode(graphics, CASCADE_J1_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_OUT1_X, outputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_J2_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, CASCADE_OUT2_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, CASCADE_R1_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C1 = " + c1Label);
         writeText(graphics, CASCADE_J1_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "R1 = " + r1Label);
         writeText(graphics, CASCADE_R2_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C2 = " + c2Label);
         writeText(graphics, CASCADE_J2_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "R2 = " + r2Label);
         writeText(graphics, CASCADE_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawSecondOrderButterworthHighPassCascade(String, String, String, String)

   /**
    * Draws a unity-gain Sallen-Key second-order high-pass. C1 and C2 are in
    * series into the positive input, R2 shunts that input to ground, and R1
    * runs above the op-amp from the capacitor junction back to the output
    * node. The output wire continues past that node to Vout.
    *
    * @param r1Label text drawn at the feedback resistor; must not be null
    * @param c1Label text drawn at the first series capacitor; must not be null
    * @param r2Label text drawn at the shunt resistor; must not be null
    * @param c2Label text drawn at the second series capacitor; must not be null
    * @return the finished schematic image
    * @throws IllegalArgumentException if any label is null
    */
   public static BufferedImage drawSecondOrderButterworthHighPassSallenKey(
      String r1Label, String c1Label, String r2Label, String c2Label)
   {
      if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)
      {
         throw new IllegalArgumentException(
            "Resistor and capacitor labels are required");
      } // if (r1Label == null || c1Label == null || r2Label == null || c2Label == null)

      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plusX = SALLEN_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = SALLEN_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int c1End = FILTER_RESISTOR_X + CAPACITOR_LENGTH;
      int c2End = SALLEN_R2_X + CAPACITOR_LENGTH;
      int r1Top = FILTER_SIGNAL_Y - RESISTOR_LENGTH;
      int r2EndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
      int groundY = r2EndY + FILTER_GROUND_DROP;
      int feedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         FILTER_UNITY_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, FILTER_UNITY_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, SALLEN_KEY_HIGH_PASS_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, FILTER_UNITY_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            FILTER_RESISTOR_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, FILTER_RESISTOR_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c1End, FILTER_SIGNAL_Y, SALLEN_N1_X, FILTER_SIGNAL_Y);
         drawWire(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, SALLEN_R2_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, SALLEN_R2_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c2End, FILTER_SIGNAL_Y, SALLEN_N2_X, FILTER_SIGNAL_Y);
         drawWire(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, plusX, FILTER_SIGNAL_Y);
         drawResistor(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, SALLEN_N2_X, r2EndY, SALLEN_N2_X, groundY);
         drawGround(graphics, SALLEN_N2_X, groundY);
         drawResistor(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, Direction.UP);
         drawWire(graphics, SALLEN_N1_X, r1Top, SALLEN_N1_X, SALLEN_TOP_Y);
         drawWire(graphics, SALLEN_N1_X, SALLEN_TOP_Y,
            FILTER_OUTPUT_JUNCTION_X, SALLEN_TOP_Y);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, SALLEN_TOP_Y,
            FILTER_OUTPUT_JUNCTION_X, outputY);
         drawOpAmp(graphics, SALLEN_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, outputY, FILTER_OUTPUT_JUNCTION_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, outputY,
            FILTER_OUTPUT_JUNCTION_X, feedbackY);
         drawWire(graphics, FILTER_OUTPUT_JUNCTION_X, feedbackY, plusX, feedbackY);
         drawWire(graphics, plusX, feedbackY, plusX, minusY);
         drawNode(graphics, SALLEN_N1_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SALLEN_N2_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, FILTER_OUTPUT_JUNCTION_X, outputY, FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, FILTER_RESISTOR_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C1 = " + c1Label);
         writeText(graphics, SALLEN_R2_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C2 = " + c2Label);
         writeText(graphics, SALLEN_N1_X + FILTER_C_LABEL_GAP,
            SALLEN_TOP_Y - FILTER_C_LABEL_GAP, "R1 = " + r1Label);
         writeText(graphics, SALLEN_N2_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "R2 = " + r2Label);
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawSecondOrderButterworthHighPassSallenKey(String, String, String, String)

   /**
    * Draws a Sallen-Key band-pass filter using the standard VCVS form. R1 and
    * C1 form the input path, R2 feeds the output back to the R1-C1 junction,
    * and C2 and R3 shunt the non-inverting input node to ground. Rf and Rg set
    * the op-amp's non-inverting gain. Component values are shown symbolically.
    *
    * @return the finished schematic image
    */
   public static BufferedImage drawSallenKeyBandPass()
   {
      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = BANDPASS_SIGNAL_Y - lowerOffset;
      int minusY = opAmpY + upperOffset;
      int outputY = opAmpY + outputOffset;
      int plusX = BANDPASS_SALLEN_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = BANDPASS_SALLEN_OP_AMP_X + FILTER_OP_AMP_WIDTH
         + OP_AMP_LEAD_LENGTH;
      int r1End = BANDPASS_R1_X + RESISTOR_LENGTH;
      int r2End = BANDPASS_R2_X + RESISTOR_LENGTH;
      int c1End = BANDPASS_C1_X + CAPACITOR_LENGTH;
      int c2EndY = BANDPASS_SIGNAL_Y + CAPACITOR_LENGTH;
      int r3EndY = BANDPASS_SIGNAL_Y + RESISTOR_LENGTH;
      int rfEndY = BANDPASS_RF_START_Y + RESISTOR_LENGTH;
      int rgEndY = BANDPASS_RG_START_Y + RESISTOR_LENGTH;

      BufferedImage image = new BufferedImage(BANDPASS_IMAGE_WIDTH,
         BANDPASS_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, BANDPASS_IMAGE_WIDTH, BANDPASS_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, BANDPASS_SALLEN_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            BANDPASS_BORDER_WIDTH, BANDPASS_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, BANDPASS_VIN_X, BANDPASS_SIGNAL_Y,
            BANDPASS_R1_X, BANDPASS_SIGNAL_Y);
         drawResistor(graphics, BANDPASS_R1_X, BANDPASS_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, r1End, BANDPASS_SIGNAL_Y,
            BANDPASS_NODE_A_X, BANDPASS_SIGNAL_Y);
         drawWire(graphics, BANDPASS_NODE_A_X, BANDPASS_SIGNAL_Y,
            BANDPASS_C1_X, BANDPASS_SIGNAL_Y);
         drawCapacitor(graphics, BANDPASS_C1_X, BANDPASS_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c1End, BANDPASS_SIGNAL_Y,
            BANDPASS_NODE_B_X, BANDPASS_SIGNAL_Y);
         drawWire(graphics, BANDPASS_NODE_B_X, BANDPASS_SIGNAL_Y,
            plusX, BANDPASS_SIGNAL_Y);

         drawWire(graphics, BANDPASS_NODE_A_X, BANDPASS_SIGNAL_Y,
            BANDPASS_NODE_A_X, BANDPASS_R2_Y);
         drawWire(graphics, BANDPASS_NODE_A_X, BANDPASS_R2_Y,
            BANDPASS_R2_X, BANDPASS_R2_Y);
         drawResistor(graphics, BANDPASS_R2_X, BANDPASS_R2_Y, Direction.RIGHT);
         drawWire(graphics, r2End, BANDPASS_R2_Y,
            BANDPASS_OUTPUT_NODE_X, BANDPASS_R2_Y);
         drawWire(graphics, BANDPASS_OUTPUT_NODE_X, BANDPASS_R2_Y,
            BANDPASS_OUTPUT_NODE_X, outputY);

         drawCapacitor(graphics, BANDPASS_C2_X, BANDPASS_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, BANDPASS_C2_X, c2EndY,
            BANDPASS_C2_X, BANDPASS_SHUNT_GROUND_Y);
         drawGround(graphics, BANDPASS_C2_X, BANDPASS_SHUNT_GROUND_Y);
         drawResistor(graphics, BANDPASS_R3_X, BANDPASS_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, BANDPASS_R3_X, r3EndY,
            BANDPASS_R3_X, BANDPASS_SHUNT_GROUND_Y);
         drawGround(graphics, BANDPASS_R3_X, BANDPASS_SHUNT_GROUND_Y);

         drawOpAmp(graphics, BANDPASS_SALLEN_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, outputY,
            BANDPASS_OUTPUT_NODE_X, outputY);
         drawWire(graphics, BANDPASS_OUTPUT_NODE_X, outputY,
            FILTER_VOUT_END_X, outputY);
         drawWire(graphics, BANDPASS_OUTPUT_NODE_X, outputY,
            BANDPASS_DIVIDER_X, outputY);
         drawWire(graphics, BANDPASS_DIVIDER_X, outputY,
            BANDPASS_DIVIDER_X, BANDPASS_RF_START_Y);
         drawResistor(graphics, BANDPASS_DIVIDER_X,
            BANDPASS_RF_START_Y, Direction.DOWN);
         drawWire(graphics, BANDPASS_DIVIDER_X, rfEndY,
            BANDPASS_DIVIDER_X, BANDPASS_FEEDBACK_NODE_Y);
         drawWire(graphics, BANDPASS_DIVIDER_X, BANDPASS_FEEDBACK_NODE_Y,
            BANDPASS_DIVIDER_X, BANDPASS_RG_START_Y);
         drawResistor(graphics, BANDPASS_DIVIDER_X,
            BANDPASS_RG_START_Y, Direction.DOWN);
         drawWire(graphics, BANDPASS_DIVIDER_X, rgEndY,
            BANDPASS_DIVIDER_X, BANDPASS_GROUND_Y);
         drawGround(graphics, BANDPASS_DIVIDER_X, BANDPASS_GROUND_Y);

         drawWire(graphics, plusX, minusY,
            BANDPASS_DIVIDER_X + FILTER_NODE_DIAMETER, minusY);
         drawWire(graphics, BANDPASS_DIVIDER_X + FILTER_NODE_DIAMETER, minusY,
            BANDPASS_DIVIDER_X + FILTER_NODE_DIAMETER,
            BANDPASS_FEEDBACK_NODE_Y);
         drawWire(graphics, BANDPASS_DIVIDER_X + FILTER_NODE_DIAMETER, BANDPASS_FEEDBACK_NODE_Y,
            BANDPASS_DIVIDER_X, BANDPASS_FEEDBACK_NODE_Y);

         drawNode(graphics, BANDPASS_NODE_A_X, BANDPASS_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_NODE_B_X, BANDPASS_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_C2_X, BANDPASS_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_R3_X, BANDPASS_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_OUTPUT_NODE_X, outputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_DIVIDER_X, BANDPASS_FEEDBACK_NODE_Y,
            FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, BANDPASS_R1_X + FILTER_R_LABEL_DX,
            BANDPASS_SIGNAL_Y - FILTER_LABEL_GAP, "R1");
         writeText(graphics, BANDPASS_C1_X + FILTER_R_LABEL_DX,
            BANDPASS_SIGNAL_Y - FILTER_LABEL_GAP, "C1");
         writeText(graphics, BANDPASS_R2_X + FILTER_R_LABEL_DX,
            BANDPASS_R2_Y - FILTER_LABEL_GAP, "R2");
         writeText(graphics, BANDPASS_C2_X + FILTER_C_LABEL_GAP,
            BANDPASS_SIGNAL_Y + (int) (CAPACITOR_LENGTH / HALF_TURN), "C2");
         writeText(graphics, BANDPASS_R3_X + FILTER_C_LABEL_GAP,
            BANDPASS_SIGNAL_Y + (int) (RESISTOR_LENGTH / HALF_TURN), "R3");
         writeText(graphics, BANDPASS_DIVIDER_X + FILTER_C_LABEL_GAP,
            BANDPASS_RF_START_Y + (int) (RESISTOR_LENGTH / HALF_TURN), "Rf");
         writeText(graphics, BANDPASS_DIVIDER_X + FILTER_C_LABEL_GAP,
            BANDPASS_RG_START_Y + (int) (RESISTOR_LENGTH / HALF_TURN), "Rg");
         writeText(graphics, FILTER_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
      }
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawSallenKeyBandPass()

   /**
    * Draws a band-pass as a first-order RC high-pass followed by a buffer and
    * a first-order RC low-pass followed by a second buffer. The first stage
    * uses C1 in series and R1 to ground; the second uses R2 in series and C2
    * to ground. The buffers isolate the RC stages. Values are symbolic.
    *
    * @return the finished schematic image
    */
   public static BufferedImage drawBandPassHighPassLowPassCascade()
   {
      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int highOpAmpY = BANDPASS_CASCADE_SIGNAL_Y - lowerOffset;
      int highMinusY = highOpAmpY + upperOffset;
      int highOutputY = highOpAmpY + outputOffset;
      int lowSignalY = highOutputY;
      int lowOpAmpY = lowSignalY - lowerOffset;
      int lowMinusY = lowOpAmpY + upperOffset;
      int lowOutputY = lowOpAmpY + outputOffset;
      int highPlusX = BANDPASS_CASCADE_HP_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int highOutputLeadX = BANDPASS_CASCADE_HP_OP_AMP_X
         + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int lowPlusX = BANDPASS_CASCADE_LP_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int lowOutputLeadX = BANDPASS_CASCADE_LP_OP_AMP_X
         + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int c1End = BANDPASS_CASCADE_C1_X + CAPACITOR_LENGTH;
      int r1EndY = BANDPASS_CASCADE_SIGNAL_Y + RESISTOR_LENGTH;
      int c2EndY = lowSignalY + CAPACITOR_LENGTH;
      int highGroundY = r1EndY + FILTER_GROUND_DROP;
      int lowGroundY = c2EndY + FILTER_GROUND_DROP;

      BufferedImage image = new BufferedImage(BANDPASS_CASCADE_IMAGE_WIDTH,
         BANDPASS_CASCADE_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, BANDPASS_CASCADE_IMAGE_WIDTH,
            BANDPASS_CASCADE_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y,
            BANDPASS_CASCADE_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            BANDPASS_CASCADE_BORDER_WIDTH, BANDPASS_CASCADE_BORDER_HEIGHT,
            FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, BANDPASS_CASCADE_VIN_X, BANDPASS_CASCADE_SIGNAL_Y,
            BANDPASS_CASCADE_C1_X, BANDPASS_CASCADE_SIGNAL_Y);
         drawCapacitor(graphics, BANDPASS_CASCADE_C1_X,
            BANDPASS_CASCADE_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c1End, BANDPASS_CASCADE_SIGNAL_Y,
            BANDPASS_CASCADE_HP_NODE_X, BANDPASS_CASCADE_SIGNAL_Y);
         drawWire(graphics, BANDPASS_CASCADE_HP_NODE_X,
            BANDPASS_CASCADE_SIGNAL_Y, highPlusX, BANDPASS_CASCADE_SIGNAL_Y);
         drawResistor(graphics, BANDPASS_CASCADE_HP_NODE_X,
            BANDPASS_CASCADE_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, BANDPASS_CASCADE_HP_NODE_X, r1EndY,
            BANDPASS_CASCADE_HP_NODE_X, highGroundY);
         drawGround(graphics, BANDPASS_CASCADE_HP_NODE_X, highGroundY);

         drawOpAmp(graphics, BANDPASS_CASCADE_HP_OP_AMP_X, highOpAmpY,
            Direction.RIGHT, FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, highOutputLeadX, highOutputY,
            BANDPASS_CASCADE_HP_OUTPUT_X, highOutputY);
         drawWire(graphics, BANDPASS_CASCADE_HP_OUTPUT_X, highOutputY,
            BANDPASS_CASCADE_R2_X, highOutputY);
         drawWire(graphics, BANDPASS_CASCADE_HP_OUTPUT_X, highOutputY,
            BANDPASS_CASCADE_HP_OUTPUT_X, BANDPASS_CASCADE_FEEDBACK_Y);
         drawWire(graphics, BANDPASS_CASCADE_HP_OUTPUT_X,
            BANDPASS_CASCADE_FEEDBACK_Y,
            highPlusX, BANDPASS_CASCADE_FEEDBACK_Y);
         drawWire(graphics, highPlusX, BANDPASS_CASCADE_FEEDBACK_Y,
            highPlusX, highMinusY);

         drawResistor(graphics, BANDPASS_CASCADE_R2_X, lowSignalY,
            Direction.RIGHT);
         drawWire(graphics, BANDPASS_CASCADE_R2_X + RESISTOR_LENGTH,
            lowSignalY, BANDPASS_CASCADE_LP_NODE_X, lowSignalY);
         drawWire(graphics, BANDPASS_CASCADE_LP_NODE_X, lowSignalY,
            lowPlusX, lowSignalY);
         drawCapacitor(graphics, BANDPASS_CASCADE_LP_NODE_X, lowSignalY,
            Direction.DOWN);
         drawWire(graphics, BANDPASS_CASCADE_LP_NODE_X, c2EndY,
            BANDPASS_CASCADE_LP_NODE_X, lowGroundY);
         drawGround(graphics, BANDPASS_CASCADE_LP_NODE_X, lowGroundY);

         drawOpAmp(graphics, BANDPASS_CASCADE_LP_OP_AMP_X, lowOpAmpY,
            Direction.RIGHT, FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, lowOutputLeadX, lowOutputY,
            BANDPASS_CASCADE_VOUT_X, lowOutputY);
         drawWire(graphics, BANDPASS_CASCADE_VOUT_X, lowOutputY,
            BANDPASS_CASCADE_VOUT_X, BANDPASS_CASCADE_FEEDBACK_Y);
         drawWire(graphics, BANDPASS_CASCADE_VOUT_X,
            BANDPASS_CASCADE_FEEDBACK_Y,
            lowPlusX, BANDPASS_CASCADE_FEEDBACK_Y);
         drawWire(graphics, lowPlusX, BANDPASS_CASCADE_FEEDBACK_Y,
            lowPlusX, lowMinusY);
         drawWire(graphics, BANDPASS_CASCADE_VOUT_X, lowOutputY,
            BANDPASS_CASCADE_VOUT_X + FILTER_VOUT_TEXT_GAP, lowOutputY);

         drawNode(graphics, BANDPASS_CASCADE_HP_NODE_X,
            BANDPASS_CASCADE_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_CASCADE_HP_OUTPUT_X, highOutputY,
            FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_CASCADE_LP_NODE_X, lowSignalY,
            FILTER_NODE_DIAMETER);
         drawNode(graphics, BANDPASS_CASCADE_VOUT_X, lowOutputY,
            FILTER_NODE_DIAMETER);
         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, BANDPASS_CASCADE_C1_X + FILTER_R_LABEL_DX,
            BANDPASS_CASCADE_SIGNAL_Y - FILTER_LABEL_GAP, "C1");
         writeText(graphics, BANDPASS_CASCADE_HP_NODE_X + FILTER_C_LABEL_GAP,
            BANDPASS_CASCADE_SIGNAL_Y + (int) (RESISTOR_LENGTH / HALF_TURN), "R1");
         writeText(graphics, BANDPASS_CASCADE_R2_X + FILTER_R_LABEL_DX,
            lowSignalY - FILTER_LABEL_GAP, "R2");
         writeText(graphics, BANDPASS_CASCADE_LP_NODE_X + FILTER_C_LABEL_GAP,
            lowSignalY + (int) (CAPACITOR_LENGTH / HALF_TURN), "C2");
         writeText(graphics, BANDPASS_CASCADE_HP_OP_AMP_X + OP_AMP_NAME_DX,
            highOutputY + OP_AMP_NAME_DY, "U1");
         writeText(graphics, BANDPASS_CASCADE_LP_OP_AMP_X + OP_AMP_NAME_DX,
            lowOutputY + OP_AMP_NAME_DY, "U2");
         writeText(graphics, BANDPASS_CASCADE_VOUT_X + FILTER_VOUT_TEXT_GAP,
            lowOutputY + FILTER_VOUT_TEXT_DY, "Vout");
      }
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawBandPassHighPassLowPassCascade()

   /**
    * Draws an active twin-T notch. The top T is C, C with R/2 to the reference
    * node; the bottom T is R, R with 2C to the same node. RQ2 connects the
    * reference node to ground and RQ1 connects it to the follower output, so
    * the output feeds the reference node. The RQ1 wire hops over the twin-T
    * return wire. The notch frequency and Q formulas are printed below.
    * Parts are named R, C, R/2, 2C, RQ1, and RQ2. No numeric values are drawn.
    *
    * @return the finished schematic image
    */
   public static BufferedImage drawActiveTwinTNotch()
   {
      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int plusX = TWIN_T_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = TWIN_T_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int c1End = TWIN_T_C1_X + CAPACITOR_LENGTH;
      int c2End = TWIN_T_C2_X + CAPACITOR_LENGTH;
      int rHalfEndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
      int cDoubleEndY = TWIN_T_REFERENCE_Y + CAPACITOR_LENGTH;
      int rq2End = TWIN_T_RQ2_X + RESISTOR_LENGTH;
      int rq1End = TWIN_T_RQ1_X + RESISTOR_LENGTH;
      int leftREnd = TWIN_T_LEFT_R_X + RESISTOR_LENGTH;
      int rightREnd = TWIN_T_RIGHT_R_X + RESISTOR_LENGTH;
      int groundY = TWIN_T_REFERENCE_Y + FILTER_GROUND_DROP;

      BufferedImage image = new BufferedImage(FILTER_IMAGE_WIDTH,
         TWIN_T_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, FILTER_IMAGE_WIDTH, TWIN_T_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, TWIN_T_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            FILTER_BORDER_WIDTH, TWIN_T_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            TWIN_T_C1_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, TWIN_T_C1_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c1End, FILTER_SIGNAL_Y, TWIN_T_C2_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, TWIN_T_C2_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, c2End, FILTER_SIGNAL_Y, plusX, FILTER_SIGNAL_Y);
         drawResistor(graphics, TWIN_T_MID_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, TWIN_T_MID_X, rHalfEndY, TWIN_T_MID_X, TWIN_T_REFERENCE_Y);
         drawCapacitor(graphics, TWIN_T_MID_X, TWIN_T_REFERENCE_Y, Direction.DOWN);
         drawWire(graphics, TWIN_T_MID_X, cDoubleEndY, TWIN_T_MID_X, TWIN_T_BOTTOM_Y);

         drawWire(graphics, TWIN_T_LEFT_NODE_X, FILTER_SIGNAL_Y,
            TWIN_T_LEFT_NODE_X, TWIN_T_BOTTOM_Y);
         drawWire(graphics, TWIN_T_LEFT_NODE_X, TWIN_T_BOTTOM_Y,
            TWIN_T_LEFT_R_X, TWIN_T_BOTTOM_Y);
         drawResistor(graphics, TWIN_T_LEFT_R_X, TWIN_T_BOTTOM_Y, Direction.RIGHT);
         drawWire(graphics, leftREnd, TWIN_T_BOTTOM_Y, TWIN_T_RIGHT_R_X, TWIN_T_BOTTOM_Y);
         drawResistor(graphics, TWIN_T_RIGHT_R_X, TWIN_T_BOTTOM_Y, Direction.RIGHT);
         drawWire(graphics, rightREnd, TWIN_T_BOTTOM_Y,
            TWIN_T_RIGHT_NODE_X, TWIN_T_BOTTOM_Y);
         drawWire(graphics, TWIN_T_RIGHT_NODE_X, TWIN_T_BOTTOM_Y,
            TWIN_T_RIGHT_NODE_X, FILTER_SIGNAL_Y);

         drawWire(graphics, TWIN_T_GROUND_X, groundY, TWIN_T_GROUND_X, TWIN_T_REFERENCE_Y);
         drawGround(graphics, TWIN_T_GROUND_X, groundY);
         drawWire(graphics, TWIN_T_GROUND_X, TWIN_T_REFERENCE_Y,
            TWIN_T_RQ2_X, TWIN_T_REFERENCE_Y);
         drawResistor(graphics, TWIN_T_RQ2_X, TWIN_T_REFERENCE_Y, Direction.RIGHT);
         drawWire(graphics, rq2End, TWIN_T_REFERENCE_Y, TWIN_T_RQ1_X, TWIN_T_REFERENCE_Y);
         drawResistor(graphics, TWIN_T_RQ1_X, TWIN_T_REFERENCE_Y, Direction.RIGHT);
         drawHoppingWire(graphics, rq1End, TWIN_T_OUTPUT_NODE_X, TWIN_T_REFERENCE_Y,
            TWIN_T_RIGHT_NODE_X);

         drawOpAmp(graphics, TWIN_T_OP_AMP_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, plusX, minusY, TWIN_T_MINUS_TAP_X, minusY);
         drawWire(graphics, TWIN_T_MINUS_TAP_X, minusY,
            TWIN_T_MINUS_TAP_X, TWIN_T_REFERENCE_Y);
         drawWire(graphics, outputLeadX, outputY, TWIN_T_VOUT_END_X, outputY);
         drawWire(graphics, TWIN_T_OUTPUT_NODE_X, outputY,
            TWIN_T_OUTPUT_NODE_X, TWIN_T_REFERENCE_Y);

         drawNode(graphics, TWIN_T_LEFT_NODE_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_MID_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_RIGHT_NODE_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_MID_X, TWIN_T_REFERENCE_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_MID_X, TWIN_T_BOTTOM_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_MINUS_TAP_X, TWIN_T_REFERENCE_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, TWIN_T_OUTPUT_NODE_X, outputY, FILTER_NODE_DIAMETER);

         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, TWIN_T_C1_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C");
         writeText(graphics, TWIN_T_C2_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C");
         writeText(graphics, TWIN_T_MID_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + RESISTOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "R/2");
         writeText(graphics, TWIN_T_MID_X + FILTER_C_LABEL_GAP,
            TWIN_T_REFERENCE_Y + CAPACITOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "2C");
         writeText(graphics, TWIN_T_RQ2_X + FILTER_R_LABEL_DX,
            TWIN_T_REFERENCE_Y - FILTER_LABEL_GAP, "RQ2");
         writeText(graphics, TWIN_T_RQ1_X + FILTER_R_LABEL_DX,
            TWIN_T_REFERENCE_Y - FILTER_LABEL_GAP, "RQ1");
         writeText(graphics, TWIN_T_LEFT_R_X + FILTER_R_LABEL_DX,
            TWIN_T_BOTTOM_Y - FILTER_LABEL_GAP, "R");
         writeText(graphics, TWIN_T_RIGHT_R_X + FILTER_R_LABEL_DX,
            TWIN_T_BOTTOM_Y - FILTER_LABEL_GAP, "R");
         writeText(graphics, TWIN_T_OP_AMP_X + OP_AMP_NAME_DX,
            outputY + OP_AMP_NAME_DY, "U1");
         writeText(graphics, TWIN_T_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            outputY + FILTER_VOUT_TEXT_DY, "Vout");
         writeText(graphics, FILTER_TITLE_X, TWIN_T_NOTE_Y, TWIN_T_FREQUENCY_NOTE);
         writeText(graphics, TWIN_T_Q_NOTE_X, TWIN_T_NOTE_Y, TWIN_T_Q_NOTE);
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawActiveTwinTNotch()

   /**
    * Draws a band-stop filter as a buffered RC low-pass and a buffered RC
    * high-pass in parallel. Each branch output goes through RS into the
    * summing node of an inverting summer whose feedback resistor is also RS.
    * The summer's + input is grounded and its - input is drawn on top.
    * Parts are named RL, CL, RH, CH, and RS. No numeric values are drawn.
    *
    * @return the finished schematic image
    */
   public static BufferedImage drawParallelLowHighPassBandStop()
   {
      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int lowOpAmpY = PARALLEL_LOW_Y - upperOffset;
      int highOpAmpY = PARALLEL_HIGH_Y - upperOffset;
      int lowMinusY = lowOpAmpY + lowerOffset;
      int highMinusY = highOpAmpY + lowerOffset;
      int lowOutputY = lowOpAmpY + outputOffset;
      int highOutputY = highOpAmpY + outputOffset;
      int lowFeedbackY = lowOpAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;
      int highFeedbackY = highOpAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;
      int plusX = PARALLEL_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int outputLeadX = PARALLEL_OP_AMP_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int rlEnd = PARALLEL_SERIES_X + RESISTOR_LENGTH;
      int chEnd = PARALLEL_SERIES_X + CAPACITOR_LENGTH;
      int clEndY = PARALLEL_LOW_Y + CAPACITOR_LENGTH;
      int rhEndY = PARALLEL_HIGH_Y + RESISTOR_LENGTH;
      int rsEnd = PARALLEL_RS_X + RESISTOR_LENGTH;
      int feedbackRsEnd = PARALLEL_FEEDBACK_RS_X + RESISTOR_LENGTH;
      int sumMinusY = PARALLEL_SUM_OP_AMP_Y + upperOffset;
      int sumPlusY = PARALLEL_SUM_OP_AMP_Y + lowerOffset;
      int sumOutputY = PARALLEL_SUM_OP_AMP_Y + outputOffset;
      int sumInputX = PARALLEL_SUM_OP_AMP_X - OP_AMP_LEAD_LENGTH;
      int sumOutputLeadX = PARALLEL_SUM_OP_AMP_X + FILTER_OP_AMP_WIDTH
         + OP_AMP_LEAD_LENGTH;

      BufferedImage image = new BufferedImage(PARALLEL_IMAGE_WIDTH,
         PARALLEL_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, PARALLEL_IMAGE_WIDTH, PARALLEL_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, PARALLEL_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            PARALLEL_BORDER_WIDTH, PARALLEL_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, PARALLEL_VIN_Y,
            PARALLEL_SPLIT_X, PARALLEL_VIN_Y);
         drawWire(graphics, PARALLEL_SPLIT_X, PARALLEL_LOW_Y,
            PARALLEL_SPLIT_X, PARALLEL_HIGH_Y);

         drawWire(graphics, PARALLEL_SPLIT_X, PARALLEL_LOW_Y,
            PARALLEL_SERIES_X, PARALLEL_LOW_Y);
         drawResistor(graphics, PARALLEL_SERIES_X, PARALLEL_LOW_Y, Direction.RIGHT);
         drawWire(graphics, rlEnd, PARALLEL_LOW_Y, plusX, PARALLEL_LOW_Y);
         drawCapacitor(graphics, PARALLEL_JUNCTION_X, PARALLEL_LOW_Y, Direction.DOWN);
         drawWire(graphics, PARALLEL_JUNCTION_X, clEndY,
            PARALLEL_JUNCTION_X, clEndY + FILTER_GROUND_DROP);
         drawGround(graphics, PARALLEL_JUNCTION_X, clEndY + FILTER_GROUND_DROP);
         drawOpAmp(graphics, PARALLEL_OP_AMP_X, lowOpAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, lowOutputY, PARALLEL_RS_X, lowOutputY);
         drawWire(graphics, PARALLEL_FOLLOWER_X, lowOutputY,
            PARALLEL_FOLLOWER_X, lowFeedbackY);
         drawWire(graphics, PARALLEL_FOLLOWER_X, lowFeedbackY, plusX, lowFeedbackY);
         drawWire(graphics, plusX, lowFeedbackY, plusX, lowMinusY);
         drawResistor(graphics, PARALLEL_RS_X, lowOutputY, Direction.RIGHT);
         drawWire(graphics, rsEnd, lowOutputY, PARALLEL_SUM_X, lowOutputY);

         drawWire(graphics, PARALLEL_SPLIT_X, PARALLEL_HIGH_Y,
            PARALLEL_SERIES_X, PARALLEL_HIGH_Y);
         drawCapacitor(graphics, PARALLEL_SERIES_X, PARALLEL_HIGH_Y, Direction.RIGHT);
         drawWire(graphics, chEnd, PARALLEL_HIGH_Y, plusX, PARALLEL_HIGH_Y);
         drawResistor(graphics, PARALLEL_JUNCTION_X, PARALLEL_HIGH_Y, Direction.DOWN);
         drawWire(graphics, PARALLEL_JUNCTION_X, rhEndY,
            PARALLEL_JUNCTION_X, rhEndY + FILTER_GROUND_DROP);
         drawGround(graphics, PARALLEL_JUNCTION_X, rhEndY + FILTER_GROUND_DROP);
         drawOpAmp(graphics, PARALLEL_OP_AMP_X, highOpAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, outputLeadX, highOutputY, PARALLEL_RS_X, highOutputY);
         drawWire(graphics, PARALLEL_FOLLOWER_X, highOutputY,
            PARALLEL_FOLLOWER_X, highFeedbackY);
         drawWire(graphics, PARALLEL_FOLLOWER_X, highFeedbackY, plusX, highFeedbackY);
         drawWire(graphics, plusX, highFeedbackY, plusX, highMinusY);
         drawResistor(graphics, PARALLEL_RS_X, highOutputY, Direction.RIGHT);
         drawWire(graphics, rsEnd, highOutputY, PARALLEL_SUM_X, highOutputY);

         drawWire(graphics, PARALLEL_SUM_X, PARALLEL_SUM_TOP_Y,
            PARALLEL_SUM_X, highOutputY);
         drawWire(graphics, PARALLEL_SUM_X, sumMinusY, sumInputX, sumMinusY);
         drawOpAmp(graphics, PARALLEL_SUM_OP_AMP_X, PARALLEL_SUM_OP_AMP_Y,
            Direction.RIGHT, FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT, true);
         drawWire(graphics, sumInputX, sumPlusY, PARALLEL_PLUS_GROUND_X, sumPlusY);
         drawWire(graphics, PARALLEL_PLUS_GROUND_X, sumPlusY,
            PARALLEL_PLUS_GROUND_X, sumPlusY + FILTER_GROUND_DROP);
         drawGround(graphics, PARALLEL_PLUS_GROUND_X, sumPlusY + FILTER_GROUND_DROP);
         drawWire(graphics, PARALLEL_SUM_X, PARALLEL_SUM_TOP_Y,
            PARALLEL_FEEDBACK_RS_X, PARALLEL_SUM_TOP_Y);
         drawResistor(graphics, PARALLEL_FEEDBACK_RS_X, PARALLEL_SUM_TOP_Y,
            Direction.RIGHT);
         drawWire(graphics, feedbackRsEnd, PARALLEL_SUM_TOP_Y,
            PARALLEL_OUTPUT_NODE_X, PARALLEL_SUM_TOP_Y);
         drawWire(graphics, PARALLEL_OUTPUT_NODE_X, PARALLEL_SUM_TOP_Y,
            PARALLEL_OUTPUT_NODE_X, sumOutputY);
         drawWire(graphics, sumOutputLeadX, sumOutputY, PARALLEL_VOUT_END_X, sumOutputY);

         drawNode(graphics, PARALLEL_SPLIT_X, PARALLEL_VIN_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_JUNCTION_X, PARALLEL_LOW_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_JUNCTION_X, PARALLEL_HIGH_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_FOLLOWER_X, lowOutputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_FOLLOWER_X, highOutputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_SUM_X, lowOutputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_SUM_X, sumMinusY, FILTER_NODE_DIAMETER);
         drawNode(graphics, PARALLEL_OUTPUT_NODE_X, sumOutputY, FILTER_NODE_DIAMETER);

         writeText(graphics, FILTER_VIN_TEXT_X, PARALLEL_VIN_Y + FILTER_VOUT_TEXT_DY,
            "Vin");
         writeText(graphics, PARALLEL_BRANCH_LABEL_X, PARALLEL_LOW_LABEL_Y,
            "Low-pass branch: cutoff fL");
         writeText(graphics, PARALLEL_BRANCH_LABEL_X, PARALLEL_HIGH_LABEL_Y,
            "High-pass branch: cutoff fH");
         writeText(graphics, PARALLEL_SERIES_X + FILTER_R_LABEL_DX,
            PARALLEL_LOW_Y - FILTER_LABEL_GAP, "RL");
         writeText(graphics, PARALLEL_JUNCTION_X + FILTER_C_LABEL_GAP,
            PARALLEL_LOW_Y + FILTER_C_LABEL_DY, "CL");
         writeText(graphics, PARALLEL_SERIES_X + FILTER_R_LABEL_DX,
            PARALLEL_HIGH_Y - FILTER_LABEL_GAP, "CH");
         writeText(graphics, PARALLEL_JUNCTION_X + FILTER_C_LABEL_GAP,
            PARALLEL_HIGH_Y + RESISTOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "RH");
         writeText(graphics, PARALLEL_RS_X + FILTER_R_LABEL_DX,
            lowOutputY - FILTER_LABEL_GAP, "RS");
         writeText(graphics, PARALLEL_RS_X + FILTER_R_LABEL_DX,
            highOutputY - FILTER_LABEL_GAP, "RS");
         writeText(graphics, PARALLEL_FEEDBACK_RS_X + FILTER_R_LABEL_DX,
            PARALLEL_SUM_TOP_Y - FILTER_LABEL_GAP, "RS");
         writeText(graphics, PARALLEL_OP_AMP_X + OP_AMP_NAME_DX,
            lowOutputY + OP_AMP_NAME_DY, "U1");
         writeText(graphics, PARALLEL_OP_AMP_X + OP_AMP_NAME_DX,
            highOutputY + OP_AMP_NAME_DY, "U2");
         writeText(graphics, PARALLEL_SUM_OP_AMP_X + OP_AMP_NAME_DX,
            sumOutputY + OP_AMP_NAME_DY, "U3");
         writeText(graphics, PARALLEL_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            sumOutputY + FILTER_VOUT_TEXT_DY, "Vout");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawParallelLowHighPassBandStop()

   /**
    * Draws a band-stop filter as the input minus a band-pass. A buffered RC
    * high-pass feeds an RC low-pass buffered by U2 with a closed-loop gain of
    * 2 (two equal RG resistors). U3 is a difference amplifier with four equal
    * RD resistors: the band-pass output VBP enters the - input and the input
    * enters the + input, so Vout = Vin - VBP. Parts are named R, C, RG, and RD.
    * No numeric values are drawn.
    *
    * @return the finished schematic image
    */
   public static BufferedImage drawInputMinusBandPassBandStop()
   {
      int upperOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_UPPER_INPUT_RATIO);
      int lowerOffset = (int) (FILTER_OP_AMP_HEIGHT * OP_AMP_LOWER_INPUT_RATIO);
      int outputOffset = (int) (FILTER_OP_AMP_HEIGHT / HALF_TURN);
      int opAmpY = FILTER_SIGNAL_Y - upperOffset;
      int minusY = opAmpY + lowerOffset;
      int outputY = opAmpY + outputOffset;
      int u1PlusX = SUBTRACT_U1_X - OP_AMP_LEAD_LENGTH;
      int u2PlusX = SUBTRACT_U2_X - OP_AMP_LEAD_LENGTH;
      int u1OutputLeadX = SUBTRACT_U1_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int u2OutputLeadX = SUBTRACT_U2_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int u1FeedbackY = opAmpY + FILTER_OP_AMP_HEIGHT + FILTER_FEEDBACK_DROP;
      int cEnd = SUBTRACT_C_X + CAPACITOR_LENGTH;
      int rEnd = SUBTRACT_R_X + RESISTOR_LENGTH;
      int shuntREndY = FILTER_SIGNAL_Y + RESISTOR_LENGTH;
      int shuntCEndY = FILTER_SIGNAL_Y + CAPACITOR_LENGTH;
      int rgEnd = SUBTRACT_RG_X + RESISTOR_LENGTH;
      int rgGroundEndY = SUBTRACT_DIVIDER_Y + RESISTOR_LENGTH;
      int u3MinusY = SUBTRACT_U3_Y + upperOffset;
      int u3PlusY = SUBTRACT_U3_Y + lowerOffset;
      int u3OutputY = SUBTRACT_U3_Y + outputOffset;
      int u3InputX = SUBTRACT_U3_X - OP_AMP_LEAD_LENGTH;
      int u3OutputLeadX = SUBTRACT_U3_X + FILTER_OP_AMP_WIDTH + OP_AMP_LEAD_LENGTH;
      int rdEnd = SUBTRACT_RD_X + RESISTOR_LENGTH;
      int feedbackRdEnd = SUBTRACT_FEEDBACK_RD_X + RESISTOR_LENGTH;
      int rdGroundEndY = SUBTRACT_PLUS_Y + RESISTOR_LENGTH;

      BufferedImage image = new BufferedImage(SUBTRACT_IMAGE_WIDTH,
         SUBTRACT_IMAGE_HEIGHT, BufferedImage.TYPE_INT_ARGB);
      Graphics2D graphics = image.createGraphics();
      try
      {
         prepareSchematic(graphics, SUBTRACT_IMAGE_WIDTH, SUBTRACT_IMAGE_HEIGHT);
         setLabelFont(graphics, Font.BOLD, FILTER_TITLE_SIZE);
         writeText(graphics, FILTER_TITLE_X, FILTER_TITLE_Y, SUBTRACT_TITLE);
         setDrawColor(graphics, Color.LIGHT_GRAY);
         drawRoundedBorder(graphics, FILTER_BORDER_X, FILTER_BORDER_Y,
            SUBTRACT_BORDER_WIDTH, SUBTRACT_BORDER_HEIGHT, FILTER_BORDER_ARC);

         setDrawColor(graphics, Color.WHITE);
         setLabelFont(graphics, Font.PLAIN, FILTER_LABEL_SIZE);
         drawWire(graphics, FILTER_VIN_WIRE_X, FILTER_SIGNAL_Y,
            SUBTRACT_C_X, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, SUBTRACT_C_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, cEnd, FILTER_SIGNAL_Y, u1PlusX, FILTER_SIGNAL_Y);
         drawResistor(graphics, SUBTRACT_HIGH_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, SUBTRACT_HIGH_JUNCTION_X, shuntREndY,
            SUBTRACT_HIGH_JUNCTION_X, shuntREndY + FILTER_GROUND_DROP);
         drawGround(graphics, SUBTRACT_HIGH_JUNCTION_X, shuntREndY + FILTER_GROUND_DROP);
         drawOpAmp(graphics, SUBTRACT_U1_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, u1OutputLeadX, outputY, SUBTRACT_LINK_X, outputY);
         drawWire(graphics, SUBTRACT_U1_OUTPUT_X, outputY,
            SUBTRACT_U1_OUTPUT_X, u1FeedbackY);
         drawWire(graphics, SUBTRACT_U1_OUTPUT_X, u1FeedbackY, u1PlusX, u1FeedbackY);
         drawWire(graphics, u1PlusX, u1FeedbackY, u1PlusX, minusY);
         drawWire(graphics, SUBTRACT_LINK_X, outputY, SUBTRACT_LINK_X, FILTER_SIGNAL_Y);
         drawWire(graphics, SUBTRACT_LINK_X, FILTER_SIGNAL_Y,
            SUBTRACT_R_X, FILTER_SIGNAL_Y);

         drawResistor(graphics, SUBTRACT_R_X, FILTER_SIGNAL_Y, Direction.RIGHT);
         drawWire(graphics, rEnd, FILTER_SIGNAL_Y, u2PlusX, FILTER_SIGNAL_Y);
         drawCapacitor(graphics, SUBTRACT_LOW_JUNCTION_X, FILTER_SIGNAL_Y, Direction.DOWN);
         drawWire(graphics, SUBTRACT_LOW_JUNCTION_X, shuntCEndY,
            SUBTRACT_LOW_JUNCTION_X, shuntCEndY + FILTER_GROUND_DROP);
         drawGround(graphics, SUBTRACT_LOW_JUNCTION_X, shuntCEndY + FILTER_GROUND_DROP);
         drawOpAmp(graphics, SUBTRACT_U2_X, opAmpY, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT);
         drawWire(graphics, u2PlusX, minusY, SUBTRACT_DIVIDER_X, minusY);
         drawWire(graphics, SUBTRACT_DIVIDER_X, minusY,
            SUBTRACT_DIVIDER_X, SUBTRACT_DIVIDER_Y);
         drawWire(graphics, SUBTRACT_DIVIDER_X, SUBTRACT_DIVIDER_Y,
            SUBTRACT_RG_X, SUBTRACT_DIVIDER_Y);
         drawResistor(graphics, SUBTRACT_RG_X, SUBTRACT_DIVIDER_Y, Direction.RIGHT);
         drawWire(graphics, rgEnd, SUBTRACT_DIVIDER_Y,
            SUBTRACT_U2_OUTPUT_X, SUBTRACT_DIVIDER_Y);
         drawWire(graphics, SUBTRACT_U2_OUTPUT_X, SUBTRACT_DIVIDER_Y,
            SUBTRACT_U2_OUTPUT_X, outputY);
         drawResistor(graphics, SUBTRACT_DIVIDER_X, SUBTRACT_DIVIDER_Y, Direction.DOWN);
         drawWire(graphics, SUBTRACT_DIVIDER_X, rgGroundEndY,
            SUBTRACT_DIVIDER_X, rgGroundEndY + FILTER_GROUND_DROP);
         drawGround(graphics, SUBTRACT_DIVIDER_X, rgGroundEndY + FILTER_GROUND_DROP);
         drawWire(graphics, u2OutputLeadX, outputY, SUBTRACT_VBP_X, outputY);
         drawWire(graphics, SUBTRACT_VBP_X, outputY, SUBTRACT_VBP_X, SUBTRACT_RETURN_Y);
         drawWire(graphics, SUBTRACT_VBP_X, SUBTRACT_RETURN_Y,
            SUBTRACT_RETURN_X, SUBTRACT_RETURN_Y);

         drawWire(graphics, SUBTRACT_RETURN_X, SUBTRACT_RETURN_Y,
            SUBTRACT_RETURN_X, u3MinusY);
         drawWire(graphics, SUBTRACT_RETURN_X, u3MinusY, SUBTRACT_RD_X, u3MinusY);
         drawResistor(graphics, SUBTRACT_RD_X, u3MinusY, Direction.RIGHT);
         drawWire(graphics, rdEnd, u3MinusY, u3InputX, u3MinusY);
         drawWire(graphics, SUBTRACT_MINUS_NODE_X, u3MinusY,
            SUBTRACT_MINUS_NODE_X, SUBTRACT_FEEDBACK_Y);
         drawWire(graphics, SUBTRACT_MINUS_NODE_X, SUBTRACT_FEEDBACK_Y,
            SUBTRACT_FEEDBACK_RD_X, SUBTRACT_FEEDBACK_Y);
         drawResistor(graphics, SUBTRACT_FEEDBACK_RD_X, SUBTRACT_FEEDBACK_Y,
            Direction.RIGHT);
         drawWire(graphics, feedbackRdEnd, SUBTRACT_FEEDBACK_Y,
            SUBTRACT_OUTPUT_NODE_X, SUBTRACT_FEEDBACK_Y);
         drawWire(graphics, SUBTRACT_OUTPUT_NODE_X, SUBTRACT_FEEDBACK_Y,
            SUBTRACT_OUTPUT_NODE_X, u3OutputY);
         drawOpAmp(graphics, SUBTRACT_U3_X, SUBTRACT_U3_Y, Direction.RIGHT,
            FILTER_OP_AMP_WIDTH, FILTER_OP_AMP_HEIGHT, true);
         drawWire(graphics, u3OutputLeadX, u3OutputY, SUBTRACT_VOUT_END_X, u3OutputY);

         drawWire(graphics, SUBTRACT_TAP_X, FILTER_SIGNAL_Y,
            SUBTRACT_TAP_X, SUBTRACT_PLUS_Y);
         drawWire(graphics, SUBTRACT_TAP_X, SUBTRACT_PLUS_Y,
            SUBTRACT_RD_X, SUBTRACT_PLUS_Y);
         drawResistor(graphics, SUBTRACT_RD_X, SUBTRACT_PLUS_Y, Direction.RIGHT);
         drawWire(graphics, rdEnd, SUBTRACT_PLUS_Y, SUBTRACT_PLUS_NODE_X, SUBTRACT_PLUS_Y);
         drawWire(graphics, SUBTRACT_PLUS_NODE_X, SUBTRACT_PLUS_Y,
            SUBTRACT_PLUS_NODE_X, u3PlusY);
         drawWire(graphics, SUBTRACT_PLUS_NODE_X, u3PlusY, u3InputX, u3PlusY);
         drawResistor(graphics, SUBTRACT_PLUS_NODE_X, SUBTRACT_PLUS_Y, Direction.DOWN);
         drawWire(graphics, SUBTRACT_PLUS_NODE_X, rdGroundEndY,
            SUBTRACT_PLUS_NODE_X, rdGroundEndY + FILTER_GROUND_DROP);
         drawGround(graphics, SUBTRACT_PLUS_NODE_X, rdGroundEndY + FILTER_GROUND_DROP);

         drawNode(graphics, SUBTRACT_TAP_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_HIGH_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_U1_OUTPUT_X, outputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_LOW_JUNCTION_X, FILTER_SIGNAL_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_DIVIDER_X, SUBTRACT_DIVIDER_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_U2_OUTPUT_X, outputY, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_MINUS_NODE_X, u3MinusY, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_PLUS_NODE_X, SUBTRACT_PLUS_Y, FILTER_NODE_DIAMETER);
         drawNode(graphics, SUBTRACT_OUTPUT_NODE_X, u3OutputY, FILTER_NODE_DIAMETER);

         writeText(graphics, FILTER_VIN_TEXT_X, FILTER_VIN_TEXT_Y, "Vin");
         writeText(graphics, SUBTRACT_C_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "C");
         writeText(graphics, SUBTRACT_HIGH_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + RESISTOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "R");
         writeText(graphics, SUBTRACT_LINK_X + SUBTRACT_V1_LABEL_DX,
            FILTER_SIGNAL_Y - SUBTRACT_V1_LABEL_RAISE, "V1");
         writeText(graphics, SUBTRACT_R_X + FILTER_R_LABEL_DX,
            FILTER_SIGNAL_Y - FILTER_LABEL_GAP, "R");
         writeText(graphics, SUBTRACT_LOW_JUNCTION_X + FILTER_C_LABEL_GAP,
            FILTER_SIGNAL_Y + FILTER_C_LABEL_DY, "C");
         writeText(graphics, SUBTRACT_RG_X + FILTER_R_LABEL_DX,
            SUBTRACT_DIVIDER_Y - FILTER_LABEL_GAP, "RG");
         writeText(graphics, SUBTRACT_DIVIDER_X + FILTER_C_LABEL_GAP,
            SUBTRACT_DIVIDER_Y + RESISTOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "RG");
         writeText(graphics, SUBTRACT_VBP_X + SUBTRACT_VBP_LABEL_DX,
            SUBTRACT_VBP_LABEL_Y, "VBP");
         writeText(graphics, SUBTRACT_GAIN_NOTE_X, SUBTRACT_GAIN_NOTE_Y,
            SUBTRACT_GAIN_NOTE);
         writeText(graphics, SUBTRACT_RC_NOTE_X, SUBTRACT_RC_NOTE_Y, SUBTRACT_RC_NOTE);
         writeText(graphics, SUBTRACT_RD_X + FILTER_R_LABEL_DX,
            u3MinusY - FILTER_LABEL_GAP, "RD");
         writeText(graphics, SUBTRACT_FEEDBACK_RD_X + FILTER_R_LABEL_DX,
            SUBTRACT_FEEDBACK_Y - FILTER_LABEL_GAP, "RD");
         writeText(graphics, SUBTRACT_RD_X + FILTER_R_LABEL_DX,
            SUBTRACT_PLUS_Y - FILTER_LABEL_GAP, "RD");
         writeText(graphics, SUBTRACT_PLUS_NODE_X + FILTER_C_LABEL_GAP,
            SUBTRACT_PLUS_Y + RESISTOR_LENGTH / 2 + FILTER_VOUT_TEXT_DY, "RD");
         writeText(graphics, SUBTRACT_U1_X + OP_AMP_NAME_DX,
            outputY + OP_AMP_NAME_DY, "U1");
         writeText(graphics, SUBTRACT_U2_X + OP_AMP_NAME_DX,
            outputY + OP_AMP_NAME_DY, "U2");
         writeText(graphics, SUBTRACT_U3_X + OP_AMP_NAME_DX,
            u3OutputY + OP_AMP_NAME_DY, "U3");
         writeText(graphics, SUBTRACT_VOUT_END_X + FILTER_VOUT_TEXT_GAP,
            u3OutputY + FILTER_VOUT_TEXT_DY, "Vout = Vin - VBP");
      } // try
      finally
      {
         graphics.dispose();
      } // finally

      return image;
   } // drawInputMinusBandPassBandStop()

   /**
    * Creates a child drawing context translated to a component origin and
    * rotated to the component direction. The caller must dispose the result.
    *
    * @param g source drawing context; must not be null
    * @param x horizontal coordinate of the component origin
    * @param y vertical coordinate of the component origin
    * @param direction direction of the component; must not be null
    * @return translated and rotated child drawing context
    */
   private static Graphics2D oriented(Graphics2D g, int x, int y,
      Direction direction)
   {
      Graphics2D componentGraphics = (Graphics2D) g.create();
      componentGraphics.translate(x, y);
      componentGraphics.rotate(direction.radians);

      return componentGraphics;
   } // oriented(Graphics2D, int, int, Direction)

   /**
    * Checks that a drawing context is present.
    *
    * @param g drawing context to check
    * @throws IllegalArgumentException if the drawing context is null
    */
   private static void requireGraphics(Graphics2D g)
   {
      if (g == null)
      {
         throw new IllegalArgumentException("Graphics2D is required");
      } // if (g == null)
   } // requireGraphics(Graphics2D)

   /**
    * Checks that the drawing context and component direction are present.
    *
    * @param g drawing context to check
    * @param direction component direction to check
    * @throws IllegalArgumentException if the drawing context or direction is
    *         null
    */
   private static void requireComponent(Graphics2D g, Direction direction)
   {
      requireGraphics(g);
      if (direction == null)
      {
         throw new IllegalArgumentException("Direction is required");
      } // if (direction == null)
   } // requireComponent(Graphics2D, Direction)
} // public final class CircuitGraphics
