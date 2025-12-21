package astro.galaxy;

import java.awt.*;
import java.awt.event.*;
// import java.awt.image.*;
// import java.util.*;
// import java.io.*;
import java.net.URI;
// import java.text.*;
import javax.swing.*;

import myutil.*;

public class StarSystem extends JPanel implements SimApp, ActionListener, WindowListener,
						ItemListener
{	
        JTextField ROTRATE;
	JTextField DT;
	JTextField WARP;
	JTextField N;
	JTextField MASSRATIO;
	JTextField VELRATIO;

	JButton START;
	JButton PAUSEPLAY;
	JButton TRAIL;
	JButton DUST;
	JButton ZOOMIN;
	JButton ZOOMOUT;
	JComboBox INTEGRATOR;

	// Menu item references for syncing with buttons
	CheckboxMenuItem menuTrailsItem;
	CheckboxMenuItem menuDustItem;

	JPanel cp;
	JPanel tp;
	JPanel bp;
	public StarSystemCanvas ssc;

	double rotrate, massratio, velratio;
	double dt;
	int warp, n;
	int integrator;
	double zoom = 8;
	final int ANIMATE=0;
	final int TRAPNEWT=1;
	final int MIDPOINT=2;
	final int RUNGEKUTTA=3;
	final int HERMITE=4;
	final int EULER=5;
	final int GASMODEL=6;

        public static void main(String[] args) {
                // Enable macOS screen menu bar
                System.setProperty("apple.laf.useScreenMenuBar", "true");
                System.setProperty("apple.awt.application.name", "Star System Simulator");

                StarSystem starSystem = new StarSystem();
                AppletFrame frame = new AppletFrame(starSystem, 1000, 1000);

                // Create macOS menu bar
                starSystem.setupMenuBar(frame);
        }

	public void init()
	{	
	    int j;

	    setFont(new Font("Courier", Font.BOLD, 12));
	    setBackground(Color.white);

	    ROTRATE = new JTextField(6);
	    DT = new JTextField(6);
	    WARP = new JTextField(6);
	    N = new JTextField(6);
	    MASSRATIO = new JTextField(6);
	    VELRATIO = new JTextField(6);
	    ROTRATE.setText("0.0");
	    DT.setText("0.01");
	    WARP.setText("5");
	    N.setText("10000");
	    MASSRATIO.setText("1");
	    VELRATIO.setText("1");

	    START   = new JButton("Start");
	    PAUSEPLAY = new JButton("Pause");
	    TRAIL = new JButton("Show Trails");
	    DUST = new JButton("Hide Dust");
	    ZOOMIN = new JButton("+");
	    ZOOMOUT = new JButton("-");

	    INTEGRATOR = new JComboBox();
	    INTEGRATOR.addItem("Midpoint (Leapfrog)");
	    INTEGRATOR.addItem("RungeKutta4");

	    START.addActionListener( this );
	    PAUSEPLAY.addActionListener( this );
	    TRAIL.addActionListener( this );
	    DUST.addActionListener( this );
	    ROTRATE.addActionListener( this );
	    DT.addActionListener( this );
	    WARP.addActionListener( this );
	    ZOOMIN.addActionListener( this );
	    ZOOMOUT.addActionListener( this );
	    INTEGRATOR.addItemListener( this );

	    START.setToolTipText("Start the simulation");
	    PAUSEPLAY.setToolTipText("Pause the simulation");
	    TRAIL.setToolTipText("Show historical trails");
	    DUST.setToolTipText("Show dust");
	    ZOOMIN.setToolTipText("Zoom in");
	    ZOOMOUT.setToolTipText("Zoom out");

	    cp = new JPanel();
	    cp.setLayout(new BoxLayout(cp, BoxLayout.X_AXIS));
	    cp.add(Box.createRigidArea(new Dimension(5,5)));
	    //cp.add(new JLabel("Integrator:"));
	    //cp.add(INTEGRATOR);

	    tp = new JPanel();
	    tp.setLayout(new BoxLayout(tp, BoxLayout.X_AXIS));
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("FrameRotationRate="));
	    tp.add(ROTRATE);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("dt="));
	    tp.add(DT);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("warp="));
	    tp.add(WARP);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("n="));
	    tp.add(N);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("m/M="));
	    tp.add(MASSRATIO);
	    tp.add(Box.createRigidArea(new Dimension(5,5)));
	    tp.add(new JLabel("v/V="));
	    tp.add(VELRATIO);

	    bp = new JPanel();
	    bp.setLayout(new BoxLayout(bp, BoxLayout.X_AXIS));
	    bp.add(START);
	    bp.add(PAUSEPLAY);
	    bp.add(TRAIL);
	    bp.add(DUST);
	    bp.add(ZOOMIN);
	    bp.add(ZOOMOUT);

	    ssc = new StarSystemCanvas();
	    // ssc.addWindowListener(this);
	    ssc.setSize(600,600);
	    ssc.setVisible(true);

	    Container c = this;
	    c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
	    c.add(ssc);
	    c.add(cp);
	    //c.add(Box.createRigidArea(new Dimension(50,50)));
	    c.add(tp);
	    c.add(bp);
	    // add(ssc);
	    // ssc.show();
	}

	public void start() {
		// No-op for this simulation
	}

	public void itemStateChanged(ItemEvent e) {
	}

        public void actionPerformed(ActionEvent e)
        {
	    int j;
	    double mv;
	    double r=0, th=0, v=0;
	    // double v_escape=0;
	    double G, r0;

	    G=1.177e-4;
	    r0 = 0.0;

	    n = SL.atoi(N.getText());
	    int n7 = (n<7)?7:n;
	    massratio = SL.atof(MASSRATIO.getText());
	    velratio = SL.atof(VELRATIO.getText());

	    double m[];
	    double x[];
	    double y[];
	    double z[];
	    double vx[];
	    double vy[];
	    double vz[];
	    double rad[];
	    Color  col[];
	    double pathx[][] = null;
	    double pathy[][] = null;
	    double[][] as = null;
	    double[][] ac = null;
	    double[][] bs = null;
	    double[][] bc = null;
	    int i, k, M=0, N=0, K=0;

	    if (INTEGRATOR.getSelectedItem().equals("Midpoint (Leapfrog)")) {
		integrator = MIDPOINT;
	    } else
	    if (INTEGRATOR.getSelectedItem().equals("RungeKutta")) {
		integrator = RUNGEKUTTA;
	    } 

	    if (e.getSource() == START) {
		Data3d.init("StarPlanetDust", n, G, massratio, velratio);
		M=Data3d.M;
		N=Data3d.N;
		K=Data3d.K;
		m=Data3d.m;
		System.err.println("3: m = "+(m[0]));
		rad=Data3d.rad;
		col=Data3d.col;
		x=Data3d.x;
		y=Data3d.y;
		z=Data3d.z;
		vx=Data3d.vx;
		System.err.println("3: vx = "+(vx[0]));
		vy=Data3d.vy;
		vz=Data3d.vz;

		rotrate = SL.atof(ROTRATE.getText());
		dt = SL.atof(DT.getText());
		warp = SL.atoi(WARP.getText());

		System.err.println("2: vx = "+(vx[0]));
		mv = 0;
		for (j=1; j<n; j++) {
		    mv += m[j]*vx[j];
		}
		vx[0] = -mv/m[0];
		mv = 0;
		for (j=1; j<n; j++) {
		    mv += m[j]*vy[j];
		}
		vy[0] = -mv/m[0];
		mv = 0;
		for (j=1; j<n; j++) {
		    mv += m[j]*vz[j];
		}
		vz[0] = -mv/m[0];

		System.err.println("1: vx = "+(vx[0]));
		ssc.setParams( n,m,x,y,z,vx,vy,vz,rad,col,
			      G,r0,rotrate,dt,warp,zoom,integrator);
		ssc.timer.start();
	    } else if (e.getSource() == PAUSEPLAY) {
		if (PAUSEPLAY.getText().equals("Pause")) {
		    PAUSEPLAY.setText("Play");
		    PAUSEPLAY.setToolTipText("Restart the simulation");
		    ssc.timer.stop();
		} else
		if (PAUSEPLAY.getText().equals("Play")) {
		    PAUSEPLAY.setText("Pause");
		    PAUSEPLAY.setToolTipText("Pause the simulation");
		    ssc.timer.start();
		} 
	    } else if (e.getSource() == TRAIL) {
		if (TRAIL.getText().equals("Show Trails")) {
		    TRAIL.setText("Hide Trails");
		    TRAIL.setToolTipText("Show historical trails");
		    ssc.setTrails(true);
		    if (menuTrailsItem != null) menuTrailsItem.setState(true);
		} else
		if (TRAIL.getText().equals("Hide Trails")) {
		    TRAIL.setText("Show Trails");
		    TRAIL.setToolTipText("Hide historical trails");
		    ssc.setTrails(false);
		    if (menuTrailsItem != null) menuTrailsItem.setState(false);
		}
	    } else if (e.getSource() == DUST) {
		if (DUST.getText().equals("Show Dust")) {
		    DUST.setText("Hide Dust");
		    DUST.setToolTipText("Show dust");
		    ssc.setDust(true);
		    if (menuDustItem != null) menuDustItem.setState(true);
		} else
		if (DUST.getText().equals("Hide Dust")) {
		    DUST.setText("Show Dust");
		    DUST.setToolTipText("Hide dust");
		    ssc.setDust(false);
		    if (menuDustItem != null) menuDustItem.setState(false);
		} 
	    } else if (e.getSource() == ZOOMIN) {
		zoom /= 2;
		if (ssc != null) {
		    ssc.setAnimEffects(rotrate,dt,warp,zoom);
		    ssc.timer.start();
		}
	    } else if (e.getSource() == ZOOMOUT) {
		zoom *= 2;
		if (ssc != null) {
		    ssc.setAnimEffects(rotrate,dt,warp,zoom);
		    ssc.timer.start();
		}
	    } else if (e.getSource() == ROTRATE) {
		rotrate = SL.atof(ROTRATE.getText());
		if (ssc != null) {
		    ssc.setAnimEffects(rotrate,dt,warp,zoom);
		    ssc.timer.start();
		}
	    } else if (e.getSource() == DT) {
		dt = SL.atof(DT.getText());
		if (ssc != null) {
		    ssc.setAnimEffects(rotrate,dt,warp,zoom);
		    ssc.timer.start();
		}
	    } else if (e.getSource() == WARP) {
		warp = SL.atoi(WARP.getText());
		if (ssc != null) {
		    ssc.setAnimEffects(rotrate,dt,warp,zoom);
		    ssc.timer.start();
		}
	    }
        }

	public void stop()
	{
	    if (ssc != null) if (ssc.timer != null) ssc.timer.stop();
	}

	public void windowClosing(WindowEvent e)
	{
	    ssc.timer.stop();
	    ssc.setVisible(false);
	}
	public void windowClosed(WindowEvent e) { }
	public void windowOpened(WindowEvent e) { }
	public void windowIconified(WindowEvent e) { ssc.timer.stop(); }
	public void windowDeiconified(WindowEvent e) { ssc.timer.start(); }
	public void windowActivated(WindowEvent e) { }
	public void windowDeactivated(WindowEvent e) { }

	public void setupMenuBar(Frame frame) {
		MenuBar menuBar = new MenuBar();

		// Controls menu
		Menu controlsMenu = new Menu("Controls");
		MenuItem startItem = new MenuItem("Start", new MenuShortcut(KeyEvent.VK_R));
		MenuItem pauseItem = new MenuItem("Pause", new MenuShortcut(KeyEvent.VK_P));
		startItem.addActionListener(e -> START.doClick());
		pauseItem.addActionListener(e -> PAUSEPLAY.doClick());
		controlsMenu.add(startItem);
		controlsMenu.add(pauseItem);

		// View menu
		Menu viewMenu = new Menu("View");
		menuTrailsItem = new CheckboxMenuItem("Show Trails", false);
		menuTrailsItem.setShortcut(new MenuShortcut(KeyEvent.VK_T));
		menuTrailsItem.addItemListener(e -> {
			if (menuTrailsItem.getState()) {
				if (TRAIL.getText().equals("Show Trails")) {
					TRAIL.doClick();
				}
			} else {
				if (TRAIL.getText().equals("Hide Trails")) {
					TRAIL.doClick();
				}
			}
		});
		viewMenu.add(menuTrailsItem);

		menuDustItem = new CheckboxMenuItem("Show Dust", true);
		menuDustItem.addItemListener(e -> {
			if (menuDustItem.getState()) {
				if (DUST.getText().equals("Show Dust")) {
					DUST.doClick();
				}
			} else {
				if (DUST.getText().equals("Hide Dust")) {
					DUST.doClick();
				}
			}
		});
		viewMenu.add(menuDustItem);

		viewMenu.addSeparator();

		MenuItem zoomInItem = new MenuItem("Zoom In", new MenuShortcut(KeyEvent.VK_EQUALS));
		MenuItem zoomOutItem = new MenuItem("Zoom Out", new MenuShortcut(KeyEvent.VK_MINUS));
		zoomInItem.addActionListener(e -> ZOOMIN.doClick());
		zoomOutItem.addActionListener(e -> ZOOMOUT.doClick());
		viewMenu.add(zoomInItem);
		viewMenu.add(zoomOutItem);

		// Help menu
		Menu helpMenu = new Menu("Help");
		MenuItem homePageItem = new MenuItem("Prof. Vanderbei's Home Page");
		homePageItem.addActionListener(e -> {
			try {
				Desktop.getDesktop().browse(new URI("https://vanderbei.princeton.edu"));
			} catch (Exception ex) {
				ex.printStackTrace();
			}
		});
		helpMenu.add(homePageItem);

		menuBar.add(controlsMenu);
		menuBar.add(viewMenu);
		menuBar.add(helpMenu);

		frame.setMenuBar(menuBar);
	}
}
