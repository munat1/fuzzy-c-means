import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.shape.Circle;
import javafx.scene.paint.Color;
import javafx.event.EventHandler;
import javafx.event.ActionEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Rectangle;
import java.util.Arrays;
import java.util.List;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.FileChooser;
import java.io.File;

public class Main extends Application {

	HBox baseLayer = new HBox();
	VBox verticalBox = new VBox();
	HBox horizontalBox_1 = new HBox();
	HBox horizontalBox_2 = new HBox();
	Pane coordinateSystem = new Pane();
	Pane layersContainer = new Pane();
	Pane pointsLayer = new Pane();
	Pane clusterLayer = new Pane();
	VBox informationBox = new VBox();
	VBox lengthinformationBox = new VBox();
	VBox animationinformationBox = new VBox();
	Scene scene = new Scene(baseLayer, 900, 627);

	int cluster_size = 3;
	int dim = 2;
	DataSet dataset_1 = new DataSet(cluster_size, dim);   // ana veri kümesi
	DataSet dataset_2 = new DataSet(cluster_size, dim);   // sadece Buttons yapıcısı için
	DataSet dataset_3 = new DataSet(cluster_size, dim);   // sadece Buttons yapıcısı için
	double eps = 1e-6;
	long seed = 42;
	Buttons buttons;

	public static void main(String[] args) {
		launch(args);
	}

	public void start(Stage stage) {
		stage.setTitle("Clustering");
		addButtons(stage);
		setupPointsLayer();
		setupClusterLayer();
		stage.setScene(scene);
		coordinateSystem.getChildren().add(pointsLayer);
		coordinateSystem.getChildren().add(clusterLayer);
		coordinateSystem.getChildren().add(layersContainer);
		verticalBox.getChildren().add(coordinateSystem);
		verticalBox.getChildren().add(horizontalBox_1);
		verticalBox.getChildren().add(horizontalBox_2);
		baseLayer.getChildren().add(verticalBox);
		informationBox.getChildren().add(lengthinformationBox);
		informationBox.getChildren().add(animationinformationBox);
		baseLayer.getChildren().add(informationBox);
		stage.show();
	}

	public void setupPointsLayer() {
		Rectangle r = new Rectangle();
		r.setX(0);
		r.setY(0);
		r.setWidth(800);
		r.setHeight(600);
		r.setFill(Color.color(0, 0, 0, 0));
		r.setOnMousePressed(new EventHandler<MouseEvent>() {
			public void handle(MouseEvent event) {
				if (buttons.addOnClick()) {
					Vector v = new Vector(event.getX(), event.getY());
					dataset_1.addVectors(v);      // artık veri kümesine de ekleniyor
					addPoint(v, false);
				}
			}
		});
		pointsLayer.getChildren().add(r);
	}

	public void setupClusterLayer() {
		Rectangle r = new Rectangle();
		r.setX(0);
		r.setY(0);
		r.setWidth(800);
		r.setHeight(600);
		r.setFill(Color.color(0, 0, 0, 0));
		clusterLayer.getChildren().add(r);
	}

	// Vector referansı alıyor: sürüklenince doğrudan o vektör güncelleniyor
	public void addPoint(Vector v, boolean center) {
		Circle point = new Circle(v._vector[0], v._vector[1], 4.0);
		if (center) point.setFill(Color.color(1, 0, 0, 1));
		point.setOnMouseDragged(new EventHandler<MouseEvent>() {
			public void handle(MouseEvent event) {
				point.setCenterX(event.getSceneX());
				point.setCenterY(event.getSceneY());
				v._vector[0] = event.getSceneX();
				v._vector[1] = event.getSceneY();
			}
		});
		pointsLayer.getChildren().add(point);
	}

	public void addClusterPoint(double x, double y, int algo_number, double col) {
		Circle point = new Circle(x, y, 4.0);
		if (algo_number == 0) {
			point.setFill(Color.color(1 - col, 1, col, 0.7));
		} else if (algo_number == 1) {
			point.setFill(Color.color(0, 0, 0, 0.7));
		} else if (algo_number == 2) {
			point.setFill(Color.color(1, 0, 0, 0.7));
		}
		clusterLayer.getChildren().add(point);
	}

	public void addButtons(Stage stage) {
		buttons = new Buttons(stage, dataset_1, dataset_2, dataset_3);

		// ---------- Choose File ----------
		buttons.addButton(horizontalBox_1, "Choose File...", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				FileChooser fileChooser = new FileChooser();
				File file = fileChooser.showOpenDialog(stage);
				if (file != null) {
					PointLoader loader = new PointLoader(file);
					pointsLayer.getChildren().clear();
					clusterLayer.getChildren().clear();
					setupPointsLayer();
					dataset_1.clear();
					for (Vector v : loader.getVectors()) {
						dataset_1.addVectors(v);
						addPoint(v, false);
					}
				}
			}
		});

		buttons.addSaveFileButton(horizontalBox_1);

		// ---------- Random Set ----------
		buttons.addButton(horizontalBox_1, "Random Set", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				pointsLayer.getChildren().clear();
				clusterLayer.getChildren().clear();
				setupPointsLayer();
				dataset_1.clear();
				dataset_1.generateRandomPoints();
				for (Vector v : dataset_1.vList) {
					addPoint(v, false);
				}
				for (Vector g : dataset_1.ground_truth) {
					addClusterPoint(g._vector[0], g._vector[1], 2, 1.0);
				}
			}
		});

		// ---------- Fuzzy c-means ----------
		buttons.addButton(horizontalBox_1, "fkM", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				if (dataset_1.vList.size() < dataset_1._center_amount) return;
				List<Double> m_values = Arrays.asList(1.1, 1.5, 2.0, 2.5, 3.0);
				double colour = 0;
				double iter = 1.0 / (m_values.size() + 1);
				for (double m : m_values) {
					dataset_1.setSeed(seed);   // her m için aynı başlangıç merkezleri
					dataset_1.calculate_Fuzzy_c_means_Clustering(eps, true, m);
					System.out.println("fkM  m=" + m
						+ "  J=" + dataset_1._zielfunktion_fuzzy
						+ "  err=" + dataset_1.centerError());
					for (Vector c : dataset_1.centers) {
						addClusterPoint(c._vector[0], c._vector[1], 0, colour);
					}
					colour += iter;
				}
			}
		});

		// ---------- k-means ----------
		buttons.addButton(horizontalBox_2, "kM", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				if (dataset_1.vList.size() < dataset_1._center_amount) return;
				DataSet km = new DataSet(dataset_1);   // aynı noktalar, ayrı merkezler
				km.setSeed(seed);                      // fkM ile aynı başlangıç
				km.build_kmeans_Clusters(true);
				System.out.println("kM   J=" + km._zielfunktion + "  err=" + km.centerError());
				for (Vector c : km.centers) {
					addClusterPoint(c._vector[0], c._vector[1], 1, 1.0);
				}
			}
		});

		// ---------- Clear ----------
		buttons.addButton(horizontalBox_2, "Clear", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				lengthinformationBox.getChildren().clear();
				animationinformationBox.getChildren().clear();
				pointsLayer.getChildren().clear();
				clusterLayer.getChildren().clear();
				dataset_1.clear();
				setupPointsLayer();
				setupClusterLayer();
			}
		});

		// ---------- Show centers: sadece noktaları gizler, merkezler kalır ----------
		buttons.addButton(horizontalBox_2, "show centers", new EventHandler<ActionEvent>() {
			public void handle(ActionEvent event) {
				pointsLayer.getChildren().clear();
			}
		});
	}
}
