package com.crunchy.cero.exceptions

class RatesUnavailableException(detail: String? = null) : Exception("Exchange rates unavailable: ${detail.orEmpty()}")
