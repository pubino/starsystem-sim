package astro.galaxy;

import java.awt.*;
import java.io.*;
import java.net.*;

import myutil.*;

public class Data3d
{
	public static double m[];
	public static double x[];
	public static double y[];
	public static double z[];
	public static double vx[];
	public static double vy[];
	public static double vz[];
	public static double rad[];
	public static double J2[];
	public static Color  col[];
	public static String  OrbName[];
	public static int M=0, N=0, K=0;
	public static double pathx[][], pathy[][], pathz[][];
	public static double rad0[];
	public static double startDate;

        static public void init(String name, int n, double G, double massratio,
				double velratio)
        {
	    int i,j,k;
	    double r=0, th=0, v=0;
	    double v_escape=0;
	    double r0=0.1;
	    double mv;
	    int n7;

	    n7 = (n<20)?20:n;

	    m = new double[n7];
	    x = new double[n7];
	    y = new double[n7];
	    z = new double[n7];
	    vx = new double[n7];
	    vy = new double[n7];
	    vz = new double[n7];
	    rad = new double[n7];
	    J2 = new double[n7]; for (j=0; j<n7; j++) J2[j] = 0;
	    rad0 = new double[n7];
	    col = new Color[n7];
	    OrbName = new String[n7];
	    startDate = 2000;

	    for (j=0; j<n7; j++) { OrbName[j] = ""; }

	    int jj;
	    pathx = null; pathy = null; pathz = null;
	    if (name.equals("StarPlanetDust")) {
	      int levels = 1;
	      for (j=0; j<n/levels; j++) {
	       for (k=0; k<levels; k++) {
		r = 5.203*(1+(k-10)/20.0);  // jupiter radius in au
		th = (2*Math.PI*j)/(n/levels);
		v = 2.76;// jupiter velocity in au/year
		v *= velratio/Math.sqrt(r/5.203);
		jj = 3 + levels*j + k;
		if (jj>=n) break;
		x[jj] = r*Math.cos(th);
		y[jj] = r*Math.sin(th);
		z[jj] = 0.0001*Math.random();
		vx[jj] = -v*Math.sin(th);
		vy[jj] = v*Math.cos(th);
		vz[jj] = 0;
	       }
	      }
	      for (j=0; j<n/levels; j++) {
	       for (k=0; k<levels; k++) {
		jj = 3 + levels*j + k;
		if (jj>=n) break;
		m[jj] = 0;
		rad[jj] = 0;
		rad0[jj] = 0;
		col[jj] = new Color((float)0.3,(float)0.3,(float)0.3);
		th = 360*j/((double) (n/(levels+0.0)));
		if (th < 60) {
		    col[jj] = new Color((float)1,(float)(th/60),(float)(0));
		} else if (th < 120) {
		    col[jj] = new Color((float)(1-(th-60)/60),(float)1,(float)(0));
		} else if (th < 180) {
		    col[jj] = new Color((float)(0),(float)1,(float)((th-120)/60));
		} else if (th < 240) {
		    col[jj] = new Color((float)(0),(float)(1-(th-180)/60),(float)(1));
		} else if (th < 300) {
		    col[jj] = new Color((float)((th-240)/60),(float)(0),(float)(1));
		} else {
		    col[jj] = new Color((float)(1), (float)(0), (float)(1-(th-300)/60));
		}
	       }
	      }
	      x[0] = 0; y[0] = 0; z[0] = 0;
	      vx[0] = 0; vy[0] = 0; vz[0] = 0;
	      col[0] = new Color((float)1.0,(float)1.0,(float)0.0);
	      col[1] = new Color((float)0.3,(float)1.0,(float)1.0);
	      m[0] = 333000;
	      rad[0] = 0.0046;
	      rad0[0] = 0.0;

	      // include jupiter
	      col[1] = new Color((float)0.3,(float)1.0,(float)1.0);
	      m[1] = 318*massratio;
	      rad[1] = 0.0004758;
	      rad0[1] = 0.0004758;
		r = 5.203;  // jupiter radius in au
		v = 2.76;   // jupiter velocity in au/year
		th = 1/((double) n);
		x[1] = r*Math.cos(th*2*Math.PI);
		y[1] = r*Math.sin(th*2*Math.PI);
		vx[1] = -v*Math.sin(th*2*Math.PI);
		vy[1] = v*Math.cos(th*2*Math.PI);

	      // include saturn
	      col[2] = new Color((float)0.3,(float)1.0,(float)1.0);
	      m[2] = 95.2; // saturn
	      rad[2] = 0.0004027;
	      rad0[2] = 0.0004027;
	      J2[2] = 0.0;
		r = 9.539;  // saturn radius in au
		th = 2/((double) n);
		v = 2.05;   // saturn velocity in au/year
		x[2] = r*Math.cos(th*2*Math.PI);
		y[2] = r*Math.sin(th*2*Math.PI);
		vx[2] = -v*Math.sin(th*2*Math.PI);
		vy[2] = v*Math.cos(th*2*Math.PI);
	    }
	}
}
