import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;

import model.Spacecraft;
import physics.KeplerOrbit;
import physics.OrbitalSimulation;
import ui.SimulationRenderer;

public class Main extends JFrame {
    private BufferedImage background, buttonLayout, exitButton, backButton, leftArrowButtonF, rightArrowButtonF, menuButton;
    private int currentScene = 0;
    private JTextField nameField, dryMassField, fuelMassField, thrustField, ispField;
    private Spacecraft spacecraft;
    private KeplerOrbit orbit;
    private OrbitalSimulation simulation;
    private SimulationRenderer simulationRenderer;
    private long lastFrameTime;
    private double SIMULATION_SPEED = 900.0;
    private JPanel enginePanel;
    private JToggleButton engineButton;
    private JToggleButton directionButton;
    private JSlider thrustSlider;
    private JLabel thrustValueLabel;
    private JLabel fuelValueLabel;

    public Main() {
        try {
            background = ImageIO.read(new File("src/sprites/backgroung_main.jpg"));
            buttonLayout = ImageIO.read(new File("src/sprites/button-layout.png"));
            exitButton = ImageIO.read(new File("src/sprites/exit-button.png"));
            backButton = ImageIO.read(new File("src/sprites/back-button.png"));
            menuButton = ImageIO.read(new File("src/sprites/menu-button.png"));
            leftArrowButtonF = ImageIO.read(new File("src/sprites/l-arrow-button-f.png"));
            rightArrowButtonF = ImageIO.read(new File("src/sprites/r-arrow-button-f.png"));
        } catch (Exception e) {
            throw new RuntimeException("Ошибка загрузки изображений", e);
        }

        setTitle("ORBITALIS");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280,720);
        setResizable(false);
        setLocationRelativeTo(null);

        JSlider volumeSlider = new JSlider(0,100,50);
        volumeSlider.setBounds(490,350,300,50);
        volumeSlider.setVisible(false);

        JPanel spacecraftPanel = new JPanel(null);
        spacecraftPanel.setBackground(new Color(235,235,235));
        spacecraftPanel.setBounds(320,125,640,400);
        Font labelFont = new Font("Arial",Font.PLAIN,18);
        String[] labels = {"Название КА:","Сухая масса (кг):","Масса топлива (кг):","Макс. тяга (Н):","Удельный импульс (с):"};
        JTextField[] fields = {
                nameField = new JTextField("Союз-29МС"),
                dryMassField = new JTextField("6200"),
                fuelMassField = new JTextField("900"),
                thrustField = new JTextField("3000"),
                ispField = new JTextField("302")
        };
        for(int i=0;i<labels.length;i++) {
            JLabel label = new JLabel(labels[i]);
            label.setFont(labelFont);
            label.setBounds(35,35+i*65,230,30);
            fields[i].setBounds(280,35+i*65,320,32);
            spacecraftPanel.add(label);
            spacecraftPanel.add(fields[i]);
        }
        spacecraftPanel.setVisible(false);

        JPanel panel = new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if(currentScene==0) {
                    g.drawImage(background,0,0,this);
                    g.drawImage(buttonLayout,512,400,this);
                    g.drawImage(buttonLayout,512,500,this);
                    g.drawImage(exitButton,20,20,this);
                    g.setColor(new Color(30,30,30));
                    g.setFont(new Font("Arial",Font.BOLD,24));
                    FontMetrics fm=g.getFontMetrics();
                    g.drawString("Играть",512+(buttonLayout.getWidth()-fm.stringWidth("Играть"))/2,
                            397+(buttonLayout.getHeight()+fm.getAscent())/2);
                    g.drawString("Настройки",512+(buttonLayout.getWidth()-fm.stringWidth("Настройки"))/2,
                            497+(buttonLayout.getHeight()+fm.getAscent())/2);
                } else if(currentScene==1) {
                    g.setColor(new Color(20,40,100)); g.fillRect(0,0,getWidth(),getHeight());
                    g.drawImage(buttonLayout,512,570,this); g.drawImage(backButton,70,50,this);
                    g.setColor(new Color(30,30,30)); g.setFont(new Font("Arial",Font.BOLD,24));
                    FontMetrics fm=g.getFontMetrics();
                    g.drawString("Начать",512+(buttonLayout.getWidth()-fm.stringWidth("Начать"))/2,
                            567+(buttonLayout.getHeight()+fm.getAscent())/2);
                } else if(currentScene==2) {
                    g.setColor(new Color(20,40,100)); g.fillRect(0,0,getWidth(),getHeight());
                    g.drawImage(backButton,70,50,this);
                    g.setColor(Color.WHITE); g.setFont(new Font("Arial",Font.BOLD,28));
                    g.drawString("Настройки",560,280); g.drawString("Громкость",560,330);
                } else if(currentScene==3) {
                    g.setColor(new Color(5,10,25));
                    g.fillRect(0,0,getWidth(),getHeight());
                    g.drawImage(leftArrowButtonF,1090,1,this);
                    g.drawImage(rightArrowButtonF,1160,1,this);
                    if(simulationRenderer!=null) {
                        Graphics2D g2=(Graphics2D)g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                        simulationRenderer.draw(g2,getWidth(),getHeight());
                        g2.dispose();
                    }
                }
            }
        };

        enginePanel = createEnginePanel();
        enginePanel.setBounds(980,115,270,485);
        enginePanel.setVisible(false);
        panel.add(volumeSlider);
        panel.add(spacecraftPanel);
        panel.add(enginePanel);

        panel.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int x=e.getX(), y=e.getY();
                if(currentScene==0 && inside(x,y,512,400,buttonLayout)) currentScene=1;
                else if(currentScene==0 && inside(x,y,512,500,buttonLayout)) currentScene=2;
                else if(currentScene==1 && inside(x,y,512,570,buttonLayout)) {
                    if(startSimulation()) currentScene=3;
                } else if((currentScene==1 || currentScene==2)
                        && inside(x,y,70,50,backButton)) currentScene=0;
                else if(currentScene==0 && inside(x,y,20,20,exitButton)) System.exit(0);
                else if(currentScene==3 && inside(x,y,1090,1,leftArrowButtonF)) SIMULATION_SPEED = SIMULATION_SPEED/10;
                else if(currentScene==3 && inside(x,y,1160,1,rightArrowButtonF)) SIMULATION_SPEED = SIMULATION_SPEED*10;
                volumeSlider.setVisible(currentScene==2);
                spacecraftPanel.setVisible(currentScene==1);
                enginePanel.setVisible(currentScene==3);
                panel.repaint();
            }
        });

        panel.addMouseWheelListener(e -> {
            if (currentScene == 3 && simulationRenderer != null) {
                simulationRenderer.zoomByWheel(e.getWheelRotation());
                panel.repaint();
            }
        });

        Timer timer = new Timer(16,e -> {
            if(currentScene==3 && simulation!=null) {
                long now=System.nanoTime();
                double realDt=Math.min((now-lastFrameTime)/1_000_000_000.0,0.1);
                lastFrameTime=now;
                simulation.update(realDt*SIMULATION_SPEED);
                fuelValueLabel.setText(String.format(java.util.Locale.US,"Топливо: %.2f кг",simulation.getRemainingFuelKg()));
                if(simulation.getRemainingFuelKg()<=0 && engineButton.isSelected()) {
                    engineButton.setSelected(false); simulation.setEngineEnabled(false);
                    engineButton.setText("Двигатель ВЫКЛ");
                }
                panel.repaint();
            }
        });
        timer.start();
        setContentPane(panel);
        setVisible(true);
    }

    private JPanel createEnginePanel() {
        JPanel p=new JPanel(null) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setComposite(AlphaComposite.SrcOver);
                g2.setColor(new Color(8, 12, 30, 80));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createLineBorder(new Color(100, 100, 180, 180)));
        JLabel title=new JLabel("ПАНЕЛЬ УПРАВЛЕНИЯ");
        title.setFont(new Font("Arial",Font.BOLD,16)); title.setForeground(Color.WHITE);
        title.setBounds(18,18,240,28); p.add(title);

        engineButton=new JToggleButton("Двигатель ВЫКЛ");
        engineButton.setBounds(20,70,230,42);
        engineButton.setFocusPainted(false);
        engineButton.addActionListener(e -> {
            boolean on=engineButton.isSelected() && simulation!=null && simulation.getRemainingFuelKg()>0;
            if(simulation!=null) simulation.setEngineEnabled(on);
            engineButton.setSelected(on);
            engineButton.setText(on?"Двигатель ВКЛ":"Двигатель ВЫКЛ");
        });
        p.add(engineButton);

        JLabel thrustLabel=new JLabel("Уровень тяги:"); thrustLabel.setForeground(Color.WHITE);
        thrustLabel.setBounds(20,140,230,24); p.add(thrustLabel);
        thrustSlider=new JSlider(0,100,100); thrustSlider.setBounds(12,165,245,48);
        thrustSlider.setMajorTickSpacing(20); thrustSlider.setPaintTicks(true); thrustSlider.setPaintLabels(true);
        thrustSlider.setOpaque(false); thrustSlider.setForeground(Color.WHITE);
        thrustSlider.addChangeListener(e -> {
            if(simulation!=null) simulation.setThrustFraction(thrustSlider.getValue()/100.0);
            if(thrustValueLabel!=null) thrustValueLabel.setText("Тяга: "+thrustSlider.getValue()+"%");
        });
        p.add(thrustSlider);
        thrustValueLabel=new JLabel("Тяга: 100%"); thrustValueLabel.setForeground(Color.WHITE);
        thrustValueLabel.setBounds(20,215,230,24); p.add(thrustValueLabel);

        JLabel directionLabel=new JLabel("Направление тяги:"); directionLabel.setForeground(Color.WHITE);
        directionLabel.setBounds(20,260,230,24); p.add(directionLabel);
        directionButton=new JToggleButton("Проградно"); directionButton.setBounds(20,290,230,38);
        directionButton.setFocusPainted(false);
        directionButton.addActionListener(e -> {
            boolean prograde=!directionButton.isSelected();
            directionButton.setText(prograde?"Проградно":"Ретроградно");
            if(simulation!=null) simulation.setPrograde(prograde);
        });
        p.add(directionButton);
        fuelValueLabel=new JLabel("Топливо: — кг"); fuelValueLabel.setForeground(Color.WHITE);
        fuelValueLabel.setBounds(20,355,230,24); p.add(fuelValueLabel);
        //JLabel note=new JLabel("  ==  "); note.setFont(new Font("Arial",Font.PLAIN,11));
        //note.setBounds(20,405,240,22); p.add(note);
        return p;
    }

    private boolean inside(int x,int y,int bx,int by,BufferedImage image) {
        return x>=bx && x<=bx+image.getWidth() && y>=by && y<=by+image.getHeight();
    }

    private boolean startSimulation() {
        try {
            spacecraft=new Spacecraft(nameField.getText().trim(),parseNumber(dryMassField.getText()),
                    parseNumber(fuelMassField.getText()),parseNumber(thrustField.getText()),parseNumber(ispField.getText()));
            orbit=new KeplerOrbit(700.0,14000.0);
            simulation=new OrbitalSimulation(spacecraft,orbit);
            simulationRenderer=new SimulationRenderer(orbit,simulation);
            simulation.setThrustFraction(thrustSlider.getValue()/100.0);
            simulation.setPrograde(true);
            engineButton.setSelected(false); engineButton.setText("Двигатель ВЫКЛ");
            directionButton.setSelected(false); directionButton.setText("Проградное");
            fuelValueLabel.setText(String.format(java.util.Locale.US,"Топливо: %.2f кг",simulation.getRemainingFuelKg()));
            lastFrameTime=System.nanoTime();
            return true;
        } catch(NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,"неправильный формат",
                    "некорректные параметры",JOptionPane.WARNING_MESSAGE);
            return false;
        } catch(IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this,ex.getMessage(),"некорректные параметры",JOptionPane.WARNING_MESSAGE);
            return false;
        }
    }

    private double parseNumber(String text) { return Double.parseDouble(text.trim().replace(',','.')); }

    public static void main(String[] args) { SwingUtilities.invokeLater(Main::new); }
}
