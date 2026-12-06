package com.example.fixtag.ui.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.fixtag.AppViewModelFactory
import com.example.fixtag.FixTag
import com.example.fixtag.R
import com.example.fixtag.data.model.IncidentAndMachine
import com.example.fixtag.data.model.IncidentSeverity
import com.example.fixtag.data.model.IncidentStatus
import com.example.fixtag.data.model.User
import com.example.fixtag.data.model.UserRole
import com.example.fixtag.data.model.isCitizen
import com.example.fixtag.data.model.isSupport
import com.example.fixtag.ui.INCIDENT_ID_KEY
import com.example.fixtag.ui.color
import com.example.fixtag.ui.label
import com.example.fixtag.ui.main.MainViewModel
import com.example.fixtag.ui.main.MainViewModelFactory
import com.example.fixtag.ui.pinColor
import com.example.fixtag.ui.showLogout
import com.example.fixtag.ui.showSeverity
import com.example.fixtag.ui.showStatus
import com.example.fixtag.ui.showSubject
import com.example.fixtag.ui.viewmodels.MapViewModel
import com.example.fixtag.ui.viewmodels.placeOf
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.toColor
import org.maplibre.android.style.expressions.Expression.toNumber
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.textAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.textColor
import org.maplibre.android.style.layers.PropertyFactory.textField
import org.maplibre.android.style.layers.PropertyFactory.textFont
import org.maplibre.android.style.layers.PropertyFactory.textIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.textSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import java.util.Locale
import kotlin.uuid.Uuid

// The incidents on a map, a tab every profile has. MapLibre draws OpenFreeMap's map, made from
// OpenStreetMap data, with no API key. The pins are a GeoJSON source with two layers over the
// map: a circle per place, coloured as in the wireframe (severity for staff, grey until triaged;
// status for citizens), and how many incidents share it. Tapping one opens a card at the bottom
class MapFragment : Fragment() {

    companion object {
        private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

        // with no connection and nothing cached, a plain background: the pins still show where
        // each problem is, relative to the others
        private const val OFFLINE_STYLE = """{"version": 8, "sources": {}, "layers": [
            {"id": "background", "type": "background", "paint": {"background-color": "#EEEAE2"}}]}"""

        private const val SOURCE = "incidents"
        private const val PINS = "incident-pins"
        private const val COUNTS = "incident-counts"

        // the order a shared pin picks its colour in, the most urgent first, as in the legend
        private val SEVERITIES = listOf(IncidentSeverity.Critical, IncidentSeverity.Medium, IncidentSeverity.Low, null)
        private val STATUSES = listOf(IncidentStatus.Received, IncidentStatus.Analysis, IncidentStatus.Resolved)

        // mainland Portugal, until there are pins to frame
        private val START = CameraPosition.Builder().target(LatLng(39.7, -8.1)).zoom(5.5).build()
    }

    private val mainViewModel: MainViewModel by activityViewModels {
        val app = requireContext().applicationContext as FixTag
        MainViewModelFactory(app.repository, app.syncScheduler)
    }

    private val viewModel: MapViewModel by viewModels {
        AppViewModelFactory((requireContext().applicationContext as FixTag).repository)
    }

    // MapView and the map live as long as the fragment's view. The rest outlives it, so coming
    // back from an incident's details finds the map where it was left, card included
    private var mapView: MapView? = null
    private var map: MapLibreMap? = null
    private var style: Style? = null          // set once the pin layers are in it
    private var offline = false               // OpenFreeMap couldn't be reached
    private var camera: CameraPosition? = null  // null until the pins were framed once
    private var selected: Uuid? = null        // the incident in the card
    private var drawn: List<MapViewModel.Pin> = emptyList()  // what the pin layers show, by index
    private val fallback = Runnable { goOffline() }

    private lateinit var overlays: View
    private lateinit var openChip: Chip
    private lateinit var untriagedChip: Chip
    private lateinit var unassignedChip: Chip
    private lateinit var legend: TextView
    private lateinit var withoutLocation: TextView
    private lateinit var offlineBanner: TextView
    private lateinit var newIncidentButton: View
    private lateinit var card: View
    private lateinit var cardTitle: TextView
    private lateinit var cardSubtitle: TextView
    private lateinit var cardBadge: TextView
    private lateinit var cardDescription: TextView
    private lateinit var cardMeta: TextView
    private lateinit var cardNavigate: Button
    private lateinit var cardDetails: Button

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        MapLibre.getInstance(requireContext())  // has to come before a MapView is inflated
        return inflater.inflate(R.layout.fragment_map, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        overlays = view.findViewById(R.id.overlays)
        openChip = view.findViewById(R.id.openChip)
        untriagedChip = view.findViewById(R.id.untriagedChip)
        unassignedChip = view.findViewById(R.id.unassignedChip)
        legend = view.findViewById(R.id.legend)
        withoutLocation = view.findViewById(R.id.withoutLocation)
        offlineBanner = view.findViewById(R.id.offlineBanner)
        newIncidentButton = view.findViewById(R.id.newIncidentButton)
        card = view.findViewById(R.id.card)
        cardTitle = view.findViewById(R.id.cardTitle)
        cardSubtitle = view.findViewById(R.id.cardSubtitle)
        cardBadge = view.findViewById(R.id.cardBadge)
        cardDescription = view.findViewById(R.id.cardDescription)
        cardMeta = view.findViewById(R.id.cardMeta)
        cardNavigate = view.findViewById(R.id.cardNavigate)
        cardDetails = view.findViewById(R.id.cardDetails)

        val switchProfileButton = view.findViewById<Button>(R.id.switchProfileButton)
        switchProfileButton.setOnClickListener { mainViewModel.switchProfile() }
        showLogout(switchProfileButton)
        newIncidentButton.setOnClickListener { findNavController().navigate(R.id.new_incident) }
        withoutLocation.setOnClickListener {
            // the list has every incident, placed or not
            requireActivity().findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = R.id.incidents
        }
        for ((chip, filter) in listOf(
            openChip to MapViewModel.Filter.Open,
            untriagedChip to MapViewModel.Filter.Untriaged,
            unassignedChip to MapViewModel.Filter.Unassigned,
        )) {
            chip.isChecked = filter in viewModel.activeFilters.value
            chip.setOnCheckedChangeListener { _, checked -> viewModel.setFilter(filter, checked) }
        }
        // every new view tries OpenFreeMap again: the connection may be back
        offline = false

        val mapView = view.findViewById<MapView>(R.id.mapView)
        this.mapView = mapView
        mapView.onCreate(savedInstanceState)
        // OpenFreeMap's style didn't load, and MapLibre had no copy of it
        mapView.addOnDidFailLoadingMapListener { goOffline() }
        mapView.getMapAsync { map ->
            this.map = map
            map.uiSettings.setRotateGesturesEnabled(false)  // north stays up
            map.uiSettings.setTiltGesturesEnabled(false)
            map.cameraPosition = camera ?: START
            map.addOnMapClickListener { point -> onMapClick(map, point) }
            loadStyle(map)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(viewModel.state, viewModel.user) { state, user -> state to user }.collect { (state, user) -> render(state, user) }
            }
        }
    }

    private fun loadStyle(map: MapLibreMap) {
        style = null
        val builder = if (offline) Style.Builder().fromJson(OFFLINE_STYLE) else Style.Builder().fromUri(STYLE_URL)
        map.setStyle(builder) { loaded ->
            mapView?.removeCallbacks(fallback)
            addPinLayers(loaded, counts = !offline)
            style = loaded
            render(viewModel.state.value, viewModel.user.value)
        }
        // Without a connection MapLibre doesn't fail, it waits for one. Its cache answers at once
        // when this map was seen before; otherwise, after a moment, the plain background
        if (!offline && MapLibre.isConnected() == false) mapView?.postDelayed(fallback, 1500)
    }

    private fun goOffline() {
        if (offline) return
        offline = true
        offlineBanner.isVisible = true
        // after the banner's layout, so the framing keeps the pins clear of it too
        offlineBanner.post { map?.let(::loadStyle) }
    }

    private fun addPinLayers(style: Style, counts: Boolean) {
        style.addSource(GeoJsonSource(SOURCE, FeatureCollection.fromFeatures(emptyList<Feature>())))
        // each feature carries its own colour and size, set in features()
        style.addLayer(CircleLayer(PINS, SOURCE).withProperties(
            circleColor(toColor(get("color"))),
            circleRadius(toNumber(get("radius"))),
            circleStrokeColor(Color.WHITE),
            circleStrokeWidth(2f),
        ))
        // the number on a shared pin. Text needs the style's fonts, which the offline style hasn't
        if (counts) style.addLayer(SymbolLayer(COUNTS, SOURCE).withProperties(
            textField(get("count")),
            textFont(arrayOf("Noto Sans Bold")),
            textSize(12f),
            textColor(toColor(get("text"))),
            textAllowOverlap(true),
            textIgnorePlacement(true),
        ))
    }

    private fun render(state: MapViewModel.State, user: User?) {
        val citizen = user?.isCitizen == true
        // the triage filters are for the staff who triage
        untriagedChip.isVisible = user?.isSupport == true
        unassignedChip.isVisible = user?.isSupport == true
        legend.text = legendText(citizen)
        withoutLocation.isVisible = state.withoutLocation > 0
        withoutLocation.text = resources.getQuantityString(
            R.plurals.map_without_location, state.withoutLocation, state.withoutLocation)

        // the card follows its incident's changes, and closes when a filter hides it
        val shown = state.pins.firstNotNullOfOrNull { pin -> pin.incidents.find { it.incident.id == selected } }
        if (shown == null) selected = null
        showCard(shown, user)

        val style = style ?: return
        drawn = state.pins
        style.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(features(state.pins, citizen))
        val map = map ?: return
        if (camera == null && state.pins.isNotEmpty()) {
            frame(map, state.pins)
            camera = map.cameraPosition
        }
    }

    private fun features(pins: List<MapViewModel.Pin>, citizen: Boolean) = FeatureCollection.fromFeatures(
        pins.mapIndexed { index, pin ->
            val colour = ContextCompat.getColor(requireContext(), pinColour(pin, citizen))
            val chosen = pin.incidents.any { it.incident.id == selected }
            Feature.fromGeometry(Point.fromLngLat(pin.longitude, pin.latitude)).apply {
                addNumberProperty("index", index)
                addStringProperty("color", hex(colour))
                // dark numbers on the light pins (yellow, light blue), white on the dark ones
                addStringProperty("text", if (ColorUtils.calculateLuminance(colour) > 0.4) "#000000" else "#FFFFFF")
                addStringProperty("count", if (pin.incidents.size > 1) pin.incidents.size.toString() else "")
                addNumberProperty("radius", (if (pin.incidents.size > 1) 13 else 9) + (if (chosen) 4 else 0))
            }
        })

    // a shared pin takes the colour of its most urgent incident
    @ColorRes
    private fun pinColour(pin: MapViewModel.Pin, citizen: Boolean): Int {
        val incidents = pin.incidents.map { it.incident }
        return if (citizen) STATUSES.first { status -> incidents.any { it.status == status } }.color()
        else SEVERITIES.first { severity -> incidents.any { it.severity == severity } }.pinColor()
    }

    private fun hex(colour: Int) = String.format(Locale.ROOT, "#%06X", colour and 0xFFFFFF)

    private fun legendText(citizen: Boolean) = buildSpannedString {
        val context = requireContext()
        // each entry's name and colour value
        val entries = if (citizen) {
            STATUSES.map { getString(it.label()) to ContextCompat.getColor(context, it.color()) }
        } else {
            SEVERITIES.map {
                getString(it?.label() ?: R.string.severity_untriaged) to ContextCompat.getColor(context, it.pinColor())
            }
        }
        for ((label, colour) in entries) {
            if (isNotEmpty()) append("   ")
            color(colour) { append("\u25CF") }
            append(" ").append(label)
        }
    }

    // every pin in view, or a street around a single one. The padding keeps them clear of the
    // chips and legend at the top and of the button at the bottom
    private fun frame(map: MapLibreMap, pins: List<MapViewModel.Pin>) {
        val places = pins.map { LatLng(it.latitude, it.longitude) }
        if (places.size == 1) {
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(places[0], 15.0))
            return
        }
        val margin = (24 * resources.displayMetrics.density).toInt()
        val height = mapView?.height ?: return
        map.moveCamera(CameraUpdateFactory.newLatLngBounds(
            LatLngBounds.Builder().includes(places).build(),
            margin, overlays.bottom + margin, margin, height - newIncidentButton.top + margin))
        if (map.cameraPosition.zoom > 15) map.moveCamera(CameraUpdateFactory.zoomTo(15.0))
    }

    private fun onMapClick(map: MapLibreMap, point: LatLng): Boolean {
        // a finger is wider than a pin: anything within 12 dp of the tap
        val at = map.projection.toScreenLocation(point)
        val slop = 12 * resources.displayMetrics.density
        val pins = map.queryRenderedFeatures(RectF(at.x - slop, at.y - slop, at.x + slop, at.y + slop), PINS)
            .mapNotNull { it.getNumberProperty("index")?.toInt() }
            .distinct()
            .mapNotNull { drawn.getOrNull(it) }
        // the pins under the finger: one place, or several that overlap at this zoom
        val incidents = pins.flatMap { pin -> pin.incidents.map { it to pin } }
        when {
            incidents.isEmpty() -> select(null)
            incidents.size == 1 -> select(incidents[0].first.incident.id, incidents[0].second)
            else -> chooseFrom(incidents)
        }
        return incidents.isNotEmpty()
    }

    private fun select(id: Uuid?, pin: MapViewModel.Pin? = null) {
        selected = id
        render(viewModel.state.value, viewModel.user.value)
        if (pin != null) keepInSight(LatLng(pin.latitude, pin.longitude))
    }

    // the card covers the bottom of the map and the chips its top: a pin under either moves to
    // halfway between them. After the card's layout, which is when its height is known
    private fun keepInSight(place: LatLng) {
        card.post {
            val map = map ?: return@post
            val mapView = mapView ?: return@post
            val margin = 24 * resources.displayMetrics.density
            val top = overlays.bottom + margin
            val bottom = card.top - margin
            val at = map.projection.toScreenLocation(place)
            if (at.y in top..bottom) return@post
            val shift = at.y - (top + bottom) / 2
            val centre = map.projection.fromScreenLocation(PointF(mapView.width / 2f, mapView.height / 2f + shift))
            map.easeCamera(CameraUpdateFactory.newLatLng(centre))
        }
    }

    // several incidents under the finger, e.g. a plant's machines: which one
    private fun chooseFrom(incidents: List<Pair<IncidentAndMachine, MapViewModel.Pin>>) {
        val citizen = viewModel.user.value?.isCitizen == true
        val labels = incidents.map { (data, _) ->
            val subject = data.machine?.let { "${it.model} (${it.serialNumber})" }
                ?: getString(data.incident.category?.label() ?: R.string.category_other)
            val badge = getString(
                if (citizen) data.incident.status.label()
                else data.incident.severity?.label() ?: R.string.severity_untriaged)
            "$subject · $badge"
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(resources.getQuantityString(R.plurals.map_incidents_here, incidents.size, incidents.size))
            .setItems(labels.toTypedArray()) { _, which ->
                val (data, pin) = incidents[which]
                select(data.incident.id, pin)
            }
            .show()
    }

    private fun showCard(data: IncidentAndMachine?, user: User?) {
        card.isVisible = data != null
        newIncidentButton.isVisible = data == null
        if (data == null) return
        val incident = data.incident
        val citizen = user?.isCitizen == true
        showSubject(data, cardTitle, cardSubtitle)
        // what each side follows: a citizen what happens to the report, staff how urgent it is
        if (citizen) cardBadge.showStatus(incident.status) else cardBadge.showSeverity(incident.severity)
        cardDescription.text = incident.description
        cardMeta.text = buildList {
            if (!citizen) add(getString(incident.status.label()))
            add(DateUtils.getRelativeTimeSpanString(incident.reportedAt.toEpochMilliseconds()).toString())
            if (incident.supports > 0) {
                add(resources.getQuantityString(R.plurals.supports_count, incident.supports, incident.supports))
            }
        }.joinToString(" · ")
        cardDetails.setOnClickListener {
            val bundle = Bundle()
            bundle.putString(INCIDENT_ID_KEY, incident.id.toString())
            findNavController().navigate(R.id.incident_details, bundle)
        }
        // a technician drives there, and the phone's navigation app knows the way
        cardNavigate.isVisible = user?.role == UserRole.Tecnico
        cardNavigate.setOnClickListener { navigateTo(data) }
    }

    private fun navigateTo(data: IncidentAndMachine) {
        val (latitude, longitude) = placeOf(data) ?: return
        // Locale.ROOT for a decimal point: in Portuguese the format would write a comma
        val uri = String.format(Locale.ROOT, "geo:%1\$.6f,%2\$.6f?q=%1\$.6f,%2\$.6f", latitude, longitude).toUri()
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: ActivityNotFoundException) {
            Snackbar.make(requireView(), R.string.map_no_navigation_app, Snackbar.LENGTH_LONG).show()
        }
    }

    // MapView has to hear about the fragment's lifecycle, to start, pause and free its renderer
    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView?.onStop()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }

    override fun onDestroyView() {
        mapView?.removeCallbacks(fallback)
        if (camera != null) camera = map?.cameraPosition ?: camera
        style = null
        map = null
        mapView?.onDestroy()
        mapView = null
        super.onDestroyView()
    }
}
