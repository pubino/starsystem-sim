package astro.galaxy;

import java.awt.*;
import java.awt.event.*;
import java.applet.*;
import java.awt.image.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.text.*;
import javax.swing.*;

import myutil.*;
import myutil.Format;

public class StarSystemCanvas extends Canvas implements ActionListener
{
	int n;
	Body3d[] p;
	double G, r0;
	double t, dt;
	int warp;
	double zoom;
	double theta, rotrate;
	Body3d pi, pj;
	double[] cum_mass;
	int integrator;
	final int ANIMATE=0;
	final int TRAPNEWT=1;
	final int MIDPOINT=2;
	final int RUNGEKUTTA=3;
	final int HERMITE=4;
	final int EULER=5;
	final int GASMODEL=6;

	public javax.swing.Timer timer=null;

	double cmax0, cmax;

	double old_x[], old_y[], old_z[], old_vx[], old_vy[], old_vz[],
	       old_ax[], old_ay[], old_az[], old_jx[], old_jy[], old_jz[];

	public void setParams(
		int n,
		double m[],
		double x[],
		double y[],
		double z[],
		double vx[],
		double vy[],
		double vz[],
		double rad[],
		Color  col[],
		double G,
		double r0,
		double rotrate,
		double dt,
		int warp,
		double zoom,
		int integrator)
	{
	    setBackground(Color.black);
	    if (timer==null) {timer = new javax.swing.Timer (25, this);}

	    int i, j;

	    this.n = n;
	    p = new Body3d[n];
	    for (j=0; j<n; j++) p[j] = new Body3d();

	    for (j=0; j<n; j++) {
		p[j].m = m[j];
		p[j].x = x[j];
		p[j].y = y[j];
		p[j].z = z[j];
		p[j].vx = vx[j];
		p[j].vy = vy[j];
		p[j].vz = vz[j];
		p[j].rad = rad[j];
		p[j].col = col[j];
	    }

	    cmax = 0.1;
	    this.G = G;
	    this.r0 = r0;
	    this.rotrate = rotrate;
	    this.dt = dt;
	    this.warp = warp;
	    this.zoom = zoom;
	    this.integrator = integrator;
	    cum_mass = new double[n];

	    // if (n<=7) {cmax = 2;} // for the Lagrange case

	    pi = new Body3d(); pj = new Body3d();

	    theta = 0;
	    t=0;
            if (integrator == MIDPOINT) {
		double r03 = r0*r0*r0;
		for (j=0; j<n; j++) {
		    p[j].ax = 0; p[j].ay = 0; p[j].az = 0;
		    for (i=0; i<3; i++) {
			if (i != j) {
			    double r = dist(p[i], p[j]);
			    double r3 = r*r*r;
			    if (r<p[i].rad) p[j].col=Color.black;
			    p[j].ax -= G * p[i].m * (p[j].x - p[i].x)/r3;
			    p[j].ay -= G * p[i].m * (p[j].y - p[i].y)/r3;
			    p[j].az -= G * p[i].m * (p[j].z - p[i].z)/r3;
			}
		    }
		}
		for (j=0; j<n; j++) {
		    p[j].vx += p[j].ax * dt/2;
		    p[j].vy += p[j].ay * dt/2;
		    p[j].vz += p[j].az * dt/2;
		}
	    }
	}

	public void destroy()
	{
	    timer.stop();
	    timer=null;
	    GL.bufferclose();
	}

	public void actionPerformed (ActionEvent event)
	{
	    int i, j, k;
	    double r03 = r0*r0*r0;
	    for (k=0; k<warp; k++) {
	      t += dt;
	      theta += dt*rotrate;
              if (integrator == MIDPOINT) {
		for (j=0; j<n; j++) {
		    p[j].x += p[j].vx * dt;
		    p[j].y += p[j].vy * dt;
		    p[j].z += p[j].vz * dt;
		}
		for (j=0; j<n; j++) {
		    p[j].ax = 0; p[j].ay = 0; p[j].az = 0;
		    for (i=0; i<3; i++) {
			if (i != j) {
			    double r = dist(p[i], p[j]);
			    double r3 = r*r*r;
			    if (r<p[i].rad) p[j].col=Color.black;
			    p[j].ax -= G * p[i].m * (p[j].x - p[i].x)/r3;
			    p[j].ay -= G * p[i].m * (p[j].y - p[i].y)/r3;
			    p[j].az -= G * p[i].m * (p[j].z - p[i].z)/r3;
			}
		    }
		}
		for (j=0; j<n; j++) {
		    p[j].vx += p[j].ax * dt;
		    p[j].vy += p[j].ay * dt;
		    p[j].vz += p[j].az * dt;
		}
	      }
	    }
	    double kinetic=0, potential=0;
	    for (j=0; j<n; j++) {
		kinetic += p[j].m*
		          (p[j].vx*p[j].vx+p[j].vy*p[j].vy+p[j].vz*p[j].vz);
		for (i=0; i<3; i++) {
		    if (i != j) {
			double r1 = dist(p[i], p[j]);
			potential -= G*p[i].m*p[j].m/r1;
		    }
		}
	    }
	    paint(getGraphics());
	    // repaint();
	}

	public void setAnimEffects(double rotrate, double dt, 
		                   int warp, double zoom)
	{
	    this.rotrate = rotrate;
	    this.dt = dt;
	    this.warp = warp;
	    this.zoom = zoom;
	}

	public void setTrails(boolean trails)
	{
	    this.trails = trails;
	    if (trails) firstpass = true;
	}

	public void setDust(boolean dust)
	{
	    this.dust = dust;
	}

	double dist( Body3d pi, Body3d pj )
	{
	    double r;
	    double xdiff = pi.x - pj.x;
	    double ydiff = pi.y - pj.y;
	    double zdiff = pi.z - pj.z;
	    r = Math.sqrt(xdiff*xdiff + ydiff*ydiff + zdiff*zdiff);
	    return r;
	}

	double dist3( Body3d pi, Body3d pj )
	{
	    double r = dist(pi, pj);
	    return r*r*r;
	}

	void qkBodySort(Body3d[] p, int left, int right) 
	{
	    int i, last;

	    if (left >= right) return;

	    BodySwap(p, left, (left+right)/2);
	    last = left;
	    for (i = left+1; i <= right; i++) 
		if (p[i].cm_dist < p[left].cm_dist)
		    BodySwap(p, ++last, i);
	    BodySwap(p, left, last);
	    qkBodySort(p, left, last-1);
	    qkBodySort(p, last+1, right);
	}

	void BodySwap(Body3d[] p, int i, int j)
	{
	    Body3d temp;

	    temp= p[i];
	    p[i] = p[j];
	    p[j] = temp;
	}

	/*
	public void repaint () { paint(); }
	public void update (Graphics g) { paint(); }
	public void paint (Graphics g) {paint();}
	*/

	boolean trails = false;
	boolean dust = true;
	boolean firstpass = true;
	public void paint (Graphics g) 
	{
	    int i, j;
	    double r;
	    double costh=Math.cos(theta), sinth=Math.sin(theta);
	    double kin=0, pot=0;
	    DecimalFormat fmt = new DecimalFormat("###,##0.###");

	  if (trails) {
	   if (firstpass) {
	    firstpass = false;
	    GL.ginit(getGraphics(), getSize().width, getSize().height, this,false);
	    GL.ortho2( -zoom, zoom, -zoom, zoom);
	    GL.color(Color.black);
	    GL.clear();
	    // GL.swapbuffers();
	   } else {
	    // GL.ginit(g, getSize().width, getSize().height, this,true);
	    GL.ortho2( -zoom, zoom, -zoom, zoom);
	    for (j=0; j<n; j++) {
		GL.color(p[j].col);
		// g.setXORMode(p[j].col);
		GL.pnt2(costh*p[j].x+sinth*p[j].y, 
			-sinth*p[j].x+costh*p[j].y);
	    }
	    // GL.swapbuffers();
	   }
	  } else {
	   if (firstpass) {
	    firstpass = false;
	    GL.ginit(getGraphics(), getSize().width, getSize().height, this,false);
	    GL.ortho2( -zoom, zoom, -zoom, zoom);
	    GL.color(Color.black);
	    GL.clear();
	    // GL.swapbuffers();
	   } else {
	    GL.ginit(getGraphics(), getSize().width, getSize().height, this,true);
	    GL.ortho2( -zoom, zoom, -zoom, zoom);


	    GL.color(Color.black);
	    GL.clear();

	    GL.color(Color.white);

	    if (dust) {
	      for (j=2; j<n; j++) {
		GL.color(p[j].col);
		GL.pnt2(costh*p[j].x+sinth*p[j].y, 
			-sinth*p[j].x+costh*p[j].y);
	      }
	    }

	    for (j=0; j<3; j++) {
		GL.color(p[j].col);
		GL.pnt2(costh*p[j].x+sinth*p[j].y, 
			-sinth*p[j].x+costh*p[j].y);
	    }
	    GL.color(Color.white);
	    GL.drawString("Time: "+fmt.format(t),-0.94*zoom,-0.94*zoom,
		    	"LEFT","BOTTOM");
	    GL.swapbuffers();

	  }
	 }
	}
}
